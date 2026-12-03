# GymFood Distribuida

Plataforma distribuida basada en microservicios Spring Boot (Arquitectura Hexagonal + EDA), frontend Angular 20, automatización de notificaciones con n8n, observabilidad distribuida con OpenTelemetry, monorepo con Turborepo e infraestructura como código con Terraform en AWS (QA y Producción).

Para el detalle completo de diagramas de alto/bajo nivel, trazabilidad SOLID/Patrones y fundamentos arquitectónicos, consulta [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md).

---

## Estructura del Monorepo

```text
gymfood-distribuida/
├── apps/
│   └── web-angular/              # Frontend SPA Angular 20 (despliegue en Amazon S3)
├── services/
│   ├── ms-01-auth/               # Autenticación, JWT y roles (Hexagonal + EDA + PostgreSQL)
│   └── ms-08-notificaciones/     # Notificaciones de bienvenida y webhook n8n (Hexagonal + EDA)
├── infra/
│   ├── n8n/                      # Flujo exportado de n8n
│   └── terraform/
│       ├── environments/{qa,prod}/
│       └── modules/{networking,frontend_s3,ecr,rds,compute}/
├── docs/
│   └── ARQUITECTURA.md           # Diagramas Mermaid, trazabilidad y fundamentos
├── .github/workflows/ci-cd.yml   # Pipeline CI/CD (Unit, Functional, Load, E2E, S3, ECR, ASG)
├── docker-compose.yml            # Entorno local (Postgres, n8n, microservicios y Angular)
├── package.json                  # Workspaces Turborepo (apps/*, services/*)
└── turbo.json                    # Pipeline de build, test, lint y dev
```

---

## Ejecución Rápida

### 1. Monorepo con Turborepo
```bash
npm install
npm run build
npm run test
```

### 2. Microservicios individuales (Maven Wrapper)
```bash
cd services/ms-01-auth && ./mvnw test
cd services/ms-08-notificaciones && ./mvnw test
```

### 3. Entorno Local Completo (Docker Compose)
```bash
docker compose up -d --build
```
- Frontend Angular (Nginx local): `http://localhost:8080`
- `ms-01-auth`: `http://localhost:8081` (`/api/auth/register`, `/api/auth/login`)
- `ms-08-notificaciones`: `http://localhost:8088` (`/api/notifications/welcome`, `/api/notifications`)
- n8n: `http://localhost:5678`
- PostgreSQL local: `localhost:5432` (`gymfood_auth`)

---

## Observabilidad (OpenTelemetry + Actuator)

Ambos microservicios exportan trazas distribuidas OTLP (`management.tracing.sampling.probability=1.0`) y propagan el contexto W3C (`traceparent`) mediante `RestClient.Builder` inyectado por Spring:

- Endpoint OTLP configurable: `OTEL_EXPORTER_OTLP_ENDPOINT` (por defecto `http://localhost:4318/v1/traces`)
- Endpoints Actuator expuestos: `/actuator/health`, `/actuator/info`, `/actuator/metrics`, `/actuator/prometheus`

---

## Infraestructura AWS y CI/CD

| Entorno | Rama | Cómputo (EC2 / ASG) | Base de Datos (RDS) | Frontend |
| --- | --- | --- | --- | --- |
| **QA** (`10.0.1.0/24`) | `qa` | `t3.micro` (ASG `1` nodo) | `db.t3.micro` Single-AZ, `1` día backup | Amazon S3 Static Website |
| **PROD** (`10.0.2.0/24`) | `main` | `t3.medium` (ASG `2-4` nodos) | `db.t3.small` Multi-AZ, `7` días backup | Amazon S3 Static Website |

El pipeline [ci-cd.yml](.github/workflows/ci-cd.yml) ejecuta pruebas unitarias, funcionales, de carga (k6) y E2E (Playwright); al hacer push a `qa` o `main`, compila el frontend hacia S3 (`aws s3 sync --delete`), construye y publica las imágenes Docker en Amazon ECR y actualiza el ASG correspondiente sin compilar en caliente dentro de EC2.
