# Arquitectura del Sistema — GymFood Distribuida

Este documento describe la arquitectura cloud, el diseño hexagonal orientado a eventos (EDA) de los microservicios, la trazabilidad de principios SOLID y patrones de diseño, la observabilidad distribuida con OpenTelemetry y los fundamentos arquitectónicos aplicados en **GymFood Distribuida**.

---

## 1. Arquitectura General en la Nube (AWS: QA vs. Producción)

El frontend Angular (`apps/web-angular`) se aloja como sitio estático en **Amazon S3**, desacoplado de las instancias de aplicación. Las peticiones hacia `/api/auth/*` y `/api/notifications/*` ingresan por el **Application Load Balancer (ALB)** en subredes públicas hacia el **Auto Scaling Group (ASG)** de EC2, cuyas instancias descargan imágenes preconstruidas desde **Amazon ECR** usando `LabInstanceProfile` (sin compilar en caliente en EC2). La base de datos administrada **Amazon RDS for PostgreSQL** reside en las subredes privadas con acceso restringido exclusivamente al puerto `5432` desde `app_sg`.

```mermaid
flowchart TB
    User["Usuario / Navegador Web"]

    subgraph AWS["AWS Cloud - us-east-1 (QA: 10.0.1.0/24 | PROD: 10.0.2.0/24)"]
        S3["Amazon S3 Static Website<br/>Frontend Angular (apps/web-angular)"]
        ECR["Amazon ECR<br/>Imagenes ms-01-auth y ms-08-notificaciones<br/>(Lifecycle: ultimas 5 imagenes)"]

        subgraph VPC["VPC (gymfood-qa-vpc / gymfood-prod-vpc)"]
            subgraph PubSubnets["Subredes Publicas (1a / 1b)"]
                ALB["Application Load Balancer (ALB)<br/>Puerto 80 HTTP -> /api/auth/* y /api/notifications/*"]
                Bastion["Bastion Host (t3.micro)<br/>Administracion SSH Puerto 22"]
            end

            subgraph AppTier["Capa de Aplicacion (ASG EC2 + LabInstanceProfile)"]
                EC2["Instancias EC2 (QA: t3.micro x1 | PROD: t3.medium x2..4)<br/>Docker Pull desde ECR:<br/>ms-01-auth:8081 | ms-08-notificaciones:8088 | n8n:5678"]
            end

            subgraph PrivSubnets["Subredes Privadas (1a / 1b)"]
                RDS["Amazon RDS PostgreSQL 16<br/>Puerto 5432 (solo desde app_sg)<br/>QA: db.t3.micro Single-AZ | PROD: db.t3.small Multi-AZ"]
            end
        end

        OTEL["Colector OTLP / Observabilidad<br/>Puerto 4318 (/v1/traces)"]
    end

    User -->|"HTTPS / HTTP Estatico"| S3
    User -->|"REST API (/api/auth, /api/notifications)"| ALB
    Bastion -.->|"SSH Puerto 22"| EC2
    ALB -->|"Forward :8081 / :8088"| EC2
    ECR -->|"aws ecr get-login-password + docker pull"| EC2
    EC2 -->|"JDBC SSL :5432 (ms-01-auth)"| RDS
    EC2 -.->|"OTLP HTTP :4318 (traceparent)"| OTEL
```

---

## 2. Diagramas de Alto y Bajo Nivel por Microservicio

### 2.1 `ms-01-auth` (`com.gymfood.auth`)

#### Alto Nivel
```mermaid
flowchart LR
    Client["Frontend Angular / Cliente REST"] -->|"POST /api/auth/register<br/>POST /api/auth/login"| InPort["Puertos Primarios (domain/port/in)<br/>RegisterUserUseCase | LoginUserUseCase"]
    InPort --> Core["Nucleo Hexagonal Java Puro<br/>(domain + application)"]
    Core -->|"UserRepositoryPort"| PG["Amazon RDS PostgreSQL<br/>(tabla users)"]
    Core -->|"PasswordEncoderPort / TokenProviderPort"| Sec["BCrypt + JWT HS256<br/>(roles: CLIENTE, JEFE, ADMIN)"]
    Core -->|"EventDispatchStrategy<br/>(UserRegisteredEvent)"| MS08["ms-08-notificaciones<br/>POST /api/notifications/welcome<br/>(+ header traceparent)"]
```

#### Bajo Nivel (Flujo Interno Puertos y Adaptadores)
```mermaid
flowchart TD
    AC["infrastructure/adapter/in/rest/AuthController<br/>DTOs: RegisterRequest, LoginRequest, AuthResponse"]
    RUC["domain/port/in/RegisterUserUseCase<br/>(RegisterCommand -> AuthResult)"]
    LUC["domain/port/in/LoginUserUseCase<br/>(LoginCommand -> AuthResult)"]
    RUS["application/service/RegisterUserService<br/>(SRP + Observer/Publisher)"]
    LUS["application/service/LoginUserService<br/>(SRP)"]
    DOM["domain/model/User (Factory: createNew, rehydrate)<br/>domain/model/UserRole (CLIENTE, JEFE, ADMIN)<br/>domain/event/UserRegisteredEvent"]

    URP["domain/port/out/UserRepositoryPort"]
    PEP["domain/port/out/PasswordEncoderPort"]
    TPP["domain/port/out/TokenProviderPort"]
    EDS["domain/port/out/EventDispatchStrategy"]
    NP["domain/port/out/NotificationPort"]

    UPA["infrastructure/adapter/out/persistence/UserPersistenceAdapter<br/>-> UserJpaRepository -> UserEntity"]
    BPA["infrastructure/adapter/out/security/BcryptPasswordAdapter"]
    JTA["infrastructure/adapter/out/security/JwtTokenAdapter -> JwtService"]
    WEDS["infrastructure/adapter/out/event/WelcomeEventDispatchStrategy"]
    NHA["infrastructure/adapter/out/event/NotificationHttpAdapter<br/>(RestClient.Builder inyectado)"]

    AC --> RUC
    AC --> LUC
    RUC -.->|implementa| RUS
    LUC -.->|implementa| LUS
    RUS --> DOM
    LUS --> DOM
    RUS --> URP
    RUS --> PEP
    RUS --> TPP
    RUS -->|"List&lt;EventDispatchStrategy&gt;"| EDS
    LUS --> URP
    LUS --> PEP
    LUS --> TPP

    URP -.->|implementa| UPA
    PEP -.->|implementa| BPA
    TPP -.->|implementa| JTA
    EDS -.->|implementa| WEDS
    WEDS --> NP
    NP -.->|implementa| NHA
```

### 2.2 `ms-08-notificaciones` (`com.gymfood.notifications`)

#### Alto Nivel
```mermaid
flowchart LR
    MS01["ms-01-auth / Cliente REST"] -->|"POST /api/notifications/welcome<br/>GET /api/notifications<br/>(propaga traceparent)"| InPort["Puertos Primarios (domain/port/in)<br/>SendWelcomeUseCase | GetNotificationHistoryUseCase"]
    InPort --> Core["Nucleo Hexagonal Java Puro<br/>(NotificationRequestedEvent -> NotificationMessage)"]
    Core -->|"NotificationHistoryPort"| Mem["Historial en Memoria"]
    Core -->|"NotificationChannelStrategy -> WebhookPort"| N8N["n8n Webhook (:5678)<br/>Header X-Gymfood-Token"]
```

#### Bajo Nivel (Flujo Interno Puertos y Adaptadores)
```mermaid
flowchart TD
    NC["infrastructure/adapter/in/rest/NotificationController<br/>DTO: NotificationRequest"]
    SWUC["domain/port/in/SendWelcomeUseCase<br/>(WelcomeCommand -> NotificationRecord)"]
    GHUC["domain/port/in/GetNotificationHistoryUseCase<br/>(-> List&lt;NotificationRecord&gt;)"]
    SWS["application/service/SendWelcomeService<br/>(SRP + Observer/Publisher)"]
    GHS["application/service/GetNotificationHistoryService<br/>(SRP)"]
    DOM["domain/event/NotificationRequestedEvent<br/>domain/model/NotificationMessage (Factory: createWelcome, from)<br/>domain/model/NotificationRecord"]

    NHP["domain/port/out/NotificationHistoryPort"]
    NCS["domain/port/out/NotificationChannelStrategy"]
    WP["domain/port/out/WebhookPort"]

    IMHA["infrastructure/adapter/out/notification/InMemoryNotificationHistoryAdapter"]
    NWCS["infrastructure/adapter/out/notification/N8nWebhookChannelStrategy"]
    NWA["infrastructure/adapter/out/notification/N8nWebhookAdapter<br/>(RestClient.Builder + X-Gymfood-Token)"]

    NC --> SWUC
    NC --> GHUC
    SWUC -.->|implementa| SWS
    GHUC -.->|implementa| GHS
    SWS --> DOM
    SWS --> NHP
    SWS -->|"List&lt;NotificationChannelStrategy&gt;"| NCS
    GHS --> NHP

    NHP -.->|implementa| IMHA
    NCS -.->|implementa| NWCS
    NWCS --> WP
    WP -.->|implementa| NWA
```

### 2.3 Flujo End-to-End con Trazabilidad OpenTelemetry (`traceparent`)

```mermaid
sequenceDiagram
    autonumber
    participant Web as Angular (S3)
    participant ALB as AWS ALB
    participant Auth as ms-01-auth (RestClient.Builder)
    participant DB as RDS PostgreSQL
    participant Notif as ms-08-notificaciones
    participant N8N as n8n Webhook
    participant OTEL as Colector OTLP (:4318)

    Web->>ALB: POST /api/auth/register
    ALB->>Auth: Forward :8081
    Auth->>DB: INSERT users (UserPersistenceAdapter)
    Auth->>Notif: POST /api/notifications/welcome [Header: traceparent]
    Notif->>N8N: POST /webhook/gymfood-notificaciones [X-Gymfood-Token + traceparent]
    Auth-->>OTEL: Span ms-01-auth (traceId compartido)
    Notif-->>OTEL: Span ms-08-notificaciones (mismo traceId)
    Auth-->>Web: 200 OK (AuthResponse con JWT)
```

---

## 3. Trazabilidad en Código (SOLID, Patrones de Diseño, Monorepo y OpenTelemetry)

| Concepto / Principio / Patrón | Ubicación Exacta en el Código | Implementación Concreta |
| --- | --- | --- |
| **SRP** (Single Responsibility) | `services/ms-01-auth/src/main/java/com/gymfood/auth/application/service/RegisterUserService.java`<br/>`services/ms-01-auth/src/main/java/com/gymfood/auth/application/service/LoginUserService.java`<br/>`services/ms-08-notificaciones/src/main/java/com/gymfood/notifications/application/service/SendWelcomeService.java`<br/>`services/ms-08-notificaciones/src/main/java/com/gymfood/notifications/application/service/GetNotificationHistoryService.java` | Cada servicio de aplicación encapsula un único caso de uso (`register`, `login`, `send`, `history`). |
| **OCP** (Open/Closed) | `services/ms-01-auth/src/main/java/com/gymfood/auth/domain/port/out/EventDispatchStrategy.java`<br/>`services/ms-08-notificaciones/src/main/java/com/gymfood/notifications/domain/port/out/NotificationChannelStrategy.java` | Los servicios reciben `List<EventDispatchStrategy>` y `List<NotificationChannelStrategy>`; agregar nuevos canales no modifica los casos de uso. |
| **ISP** (Interface Segregation) | `services/ms-01-auth/src/main/java/com/gymfood/auth/domain/port/in/RegisterUserUseCase.java`<br/>`services/ms-01-auth/src/main/java/com/gymfood/auth/domain/port/in/LoginUserUseCase.java`<br/>`services/ms-08-notificaciones/src/main/java/com/gymfood/notifications/domain/port/in/SendWelcomeUseCase.java`<br/>`services/ms-08-notificaciones/src/main/java/com/gymfood/notifications/domain/port/in/GetNotificationHistoryUseCase.java` | Una interfaz específica por caso de uso para no obligar a los adaptadores a depender de métodos que no usan. |
| **DIP** (Dependency Inversion) | `services/*/src/main/java/com/gymfood/*/domain/port/out/*`<br/>`services/ms-01-auth/src/main/java/com/gymfood/auth/infrastructure/config/BeanConfiguration.java`<br/>`services/ms-08-notificaciones/src/main/java/com/gymfood/notifications/infrastructure/config/BeanConfiguration.java` | `domain` y `application` son Java puro; toda inyección concreta de infraestructura ocurre en `BeanConfiguration`. |
| **Factory Method** | `services/ms-01-auth/src/main/java/com/gymfood/auth/domain/model/User.java`<br/>`services/ms-08-notificaciones/src/main/java/com/gymfood/notifications/domain/model/NotificationMessage.java` | `User.createNew(...)`, `User.rehydrate(...)`, `NotificationMessage.createWelcome(...)` y `NotificationMessage.from(NotificationRequestedEvent)`. |
| **Adapter** | `UserPersistenceAdapter.java`, `JwtTokenAdapter.java`, `BcryptPasswordAdapter.java`, `NotificationHttpAdapter.java`, `N8nWebhookAdapter.java`, `InMemoryNotificationHistoryAdapter.java` | Traducen JPA/PostgreSQL, JJWT, BCrypt, HTTP (`RestClient`) e historial en memoria hacia puertos del dominio. |
| **Strategy** | `WelcomeEventDispatchStrategy.java` (`EventDispatchStrategy`)<br/>`N8nWebhookChannelStrategy.java` (`NotificationChannelStrategy`) | Encapsulan la estrategia concreta de despacho por canal (`MS-08` y webhook `n8n`). |
| **Observer / Event Publisher** | `RegisterUserService.java` (`publish(DomainEvent)` con `UserRegisteredEvent`)<br/>`SendWelcomeService.java` (`NotificationRequestedEvent` hacia `List<NotificationChannelStrategy>`) | Desacoplan la emisión de eventos inmutables (`record`) de sus suscriptores/canales. |
| **Monorepo (Turborepo)** | `package.json` (raíz), `turbo.json`, `services/ms-01-auth/package.json`, `services/ms-08-notificaciones/package.json`, `apps/web-angular/package.json` | Workspaces `apps/*` y `services/*` con pipeline `build` (`dist/**`, `target/**`), `test`, `lint` y `dev`. |
| **Observabilidad (OpenTelemetry)** | `services/ms-01-auth/pom.xml`, `services/ms-08-notificaciones/pom.xml`, `application.properties`, `NotificationHttpAdapter.java`, `N8nWebhookAdapter.java` | `spring-boot-starter-actuator`, `spring-boot-starter-opentelemetry`, `micrometer-tracing-bridge-otel`, `opentelemetry-exporter-otlp`, `spring-boot-starter-restclient` y propagación W3C mediante `RestClient.Builder`. |

---

## 4. Comparativa de Infraestructura y Costos: QA vs. Producción

| Recurso AWS | QA (`infra/terraform/environments/qa/main.tf`) | Producción (`infra/terraform/environments/prod/main.tf`) | Justificación |
| --- | --- | --- | --- |
| **Prefijo de recursos** | `gymfood-qa-*` | `gymfood-prod-*` | Aislamiento lógico completo de nombres y etiquetas. |
| **Bloque CIDR VPC** | `10.0.1.0/24` | `10.0.2.0/24` | Evita solapamiento de red entre ambientes. |
| **Cómputo EC2** | `t3.micro` | `t3.medium` | QA minimiza costo de CPU/RAM; PROD soporta carga concurrente de ambos microservicios y n8n. |
| **Auto Scaling Group** | `min=1`, `desired=1`, `max=1` | `min=2`, `desired=2`, `max=4` | QA opera con nodo único fijo; PROD garantiza alta disponibilidad y elasticidad horizontal. |
| **Base de datos RDS** | `db.t3.micro`, `20` GB gp3, `multi_az = false` | `db.t3.small`, `50` GB gp3, `multi_az = true` | QA evita duplicar el costo de réplica síncrona; PROD garantiza failover automático Multi-AZ. |
| **Backups y snapshot RDS** | `backup_retention_period = 1`, `skip_final_snapshot = true` | `backup_retention_period = 7`, `skip_final_snapshot = false` | Destrucción ágil sin costos residuales en QA; protección ante pérdida de datos en PROD. |
| **Frontend S3** | `force_destroy = true` (Static Website Hosting) | `force_destroy = false` (Static Website Hosting) | Costo mínimo por almacenamiento/transferencia sin instancias Nginx en nube. |
| **Amazon ECR** | Lifecycle policy: últimas `5` imágenes | Lifecycle policy: últimas `5` imágenes | Limita almacenamiento de artefactos antiguos en ambos entornos. |

---

## 5. Fundamentos de Arquitectura Distribuida

### 5.1 ¿Por qué Amazon S3 en lugar de EC2 para el frontend SPA?
El frontend `apps/web-angular` compila a archivos estáticos (`HTML`, `JS`, `CSS`) en `dist/web-angular/browser`. Servir esos artefactos desde **Amazon S3 (Static Website Hosting)** elimina servidores web (Nginx/EC2) siempre encendidos, reduce superficie de ataque, escala automáticamente ante picos de tráfico y disminuye drásticamente el costo operativo respecto a mantener instancias EC2 dedicadas para contenido estático. En desarrollo local se mantiene `web-angular` en `docker-compose.yml` para pruebas integradas en contenedor.

### 5.2 Abstracción de cómputo con Amazon ECS y AWS Fargate
Mientras que nuestro despliegue actual utiliza un ASG de EC2 ejecutando Docker mediante `docker pull` desde ECR (compatible con las restricciones de `LabInstanceProfile` en AWS Academy), en un modelo serverless de contenedores **Amazon ECS con AWS Fargate** elimina la administración de máquinas virtuales subyacentes (parcheo de SO, aprovisionamiento de AMI, capacidad del clúster EC2). El equipo define únicamente *Task Definitions* (imagen ECR, CPU, memoria, variables de entorno e IAM Role) y Fargate aprovisiona y escala el cómputo por tarea de forma transparente.

### 5.3 Amazon Bedrock como servicio gestionado de IA generativa
Si la plataforma incorpora capacidades de IA generativa (por ejemplo, recomendaciones nutricionales personalizadas para clientes), **Amazon Bedrock** ofrece acceso mediante API unificada a modelos fundacionales sin gestionar GPUs ni servidores de inferencia. Su integración nativa con **IAM** (permisos por rol sin llaves estáticas) y **VPC Endpoints / PrivateLink** mantiene el tráfico dentro de la red privada de AWS bajo políticas de seguridad empresariales.

### 5.4 Federación de identidad con Keycloak y Active Directory (OIDC / OAuth2 / JWT)
Actualmente `ms-01-auth` emite tokens **JWT HS256** propios (`JwtService`) con roles `CLIENTE`, `JEFE` y `ADMIN`. En un escenario corporativo federado, **Keycloak** actúa como *Identity Broker* conectándose por LDAP/SAML/OIDC con **Active Directory**, emitiendo tokens estándar **OAuth 2.0 / OpenID Connect (OIDC)** firmados con llaves asimétricas (`JWKS`). Los microservicios pasarían a validar firmas vía `OAuth2 Resource Server` sin almacenar credenciales corporativas ni duplicar gestión de usuarios.

### 5.5 Tipos de balanceadores ELB (ALB, NLB, GWLB) e integración con Cloudflare (:443)
AWS Elastic Load Balancing ofrece tres tipos principales:
- **ALB (Application Load Balancer, Capa 7 HTTP/HTTPS):** utilizado en GymFood (`aws_lb`) para enrutar por ruta (`/api/auth/*` -> `:8081`, `/api/notifications/*` -> `:8088`).
- **NLB (Network Load Balancer, Capa 4 TCP/UDP):** orientado a latencia ultrabaja, IPs estáticas y tráfico binario/gRPC/TLS *passthrough*.
- **GWLB (Gateway Load Balancer, Capa 3 IP):** diseñado para inspeccionar tráfico transparente mediante appliances de red/firewalls virtuales (GENEVE).

Al integrar **Cloudflare** delante de la aplicación, el cliente negocia **HTTPS en el puerto 443** contra el borde CDN/WAF de Cloudflare (mitigación DDoS, caché de estáticos y terminación TLS), y Cloudflare reenvía el tráfico hacia el origen AWS (ALB/S3) bajo políticas TLS estrictas y reglas de firewall que restringen el acceso directo al origen.

### 5.6 SSR vs. CSR y arquitectura de Astro (Islands Architecture sin VDOM)
- **CSR (*Client-Side Rendering*):** el servidor entrega un `index.html` mínimo y el navegador descarga el bundle JavaScript para construir e hidratar la interfaz en cliente (modelo usado por la SPA de `apps/web-angular` alojada en S3).
- **SSR (*Server-Side Rendering*):** el servidor genera el HTML inicial por petición, mejorando *First Contentful Paint* y SEO a costa de cómputo en servidor.
- **Astro (Islands Architecture):** a diferencia de librerías basadas en **Virtual DOM (VDOM)** como React que requieren reconciliar un árbol completo en memoria, Astro compila páginas estáticas con **cero JavaScript por defecto** y aísla la interactividad en *islas* independientes hidratadas bajo demanda. Además, los cambios de estado dentro de una isla en el navegador se ejecutan en tiempo de ejecución del cliente y **no requieren recompilar (rebuild)** la aplicación.

### 5.7 Rol de SDD, ODD y trazabilidad distribuida con OpenTelemetry
- **SDD (*System / Software Design Document*):** documenta la arquitectura lógica y estructural (arquitectura hexagonal, contratos de puertos, eventos EDA, decisiones de base de datos y patrones de diseño).
- **ODD (*Operational Design Document*):** documenta la operación en producción (topología AWS QA/Prod, dimensionamiento, políticas de escalado ASG, respaldos RDS, despliegue CI/CD y monitoreo).
- **Trazabilidad distribuida con OpenTelemetry:** al usar `micrometer-tracing-bridge-otel`, `opentelemetry-exporter-otlp` y `RestClient.Builder` inyectado por Spring, cada petición HTTP en `ms-01-auth` genera un `traceId` único y propaga automáticamente la cabecera W3C **`traceparent`** hacia `ms-08-notificaciones`, permitiendo reconstruir la cadena completa de latencia y errores entre microservicios en cualquier backend OTLP (Jaeger, Grafana Tempo o AWS X-Ray via collector).
