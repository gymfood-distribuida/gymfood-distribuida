package com.gymfood.inventario;

import com.gymfood.inventario.infrastructure.out.client.InMemoryCaducidadNotificationAdapter;
import com.gymfood.inventario.infrastructure.out.persistence.repository.SpringDataLoteInventarioRepository;
import com.gymfood.inventario.infrastructure.out.persistence.repository.SpringDataSaldoProductoRepository;
import com.gymfood.inventario.infrastructure.security.CognitoJwtAuthenticationConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class InventarioControllerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private SpringDataLoteInventarioRepository loteRepository;

    @Autowired
    private SpringDataSaldoProductoRepository saldoRepository;

    @Autowired
    private InMemoryCaducidadNotificationAdapter caducidadNotificationAdapter;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();
        loteRepository.deleteAll();
        saldoRepository.deleteAll();
        caducidadNotificationAdapter.clear();
    }

    @Test
    @DisplayName("GET /actuator/health es publico")
    void actuatorHealthEsPublico() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /reservar supera stockWeb -> responde HTTP 409 Conflict con stockFisico, stockWeb y mensaje")
    void reservarPorEncimaDeStockWebRetorna409Conflict() throws Exception {
        String fechaVenc = LocalDate.now().plusDays(45).toString();
        String loteJson = """
                {
                  "productoId": "PROD-409",
                  "nombreProducto": "Shaker Pro",
                  "numeroLote": "LOTE-409",
                  "cantidad": 1,
                  "fechaVencimiento": "%s"
                }
                """.formatted(fechaVenc);

        mockMvc.perform(post("/api/v1/inventario/lotes")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_EMPLEADO")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loteJson))
                .andExpect(status().isCreated());

        // Publico solo ve stockWeb=0 (sin campo stockFisico)
        mockMvc.perform(get("/api/v1/inventario/stock/PROD-409"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productoId").value("PROD-409"))
                .andExpect(jsonPath("$.stockWeb").value(0))
                .andExpect(jsonPath("$.stockFisico").doesNotExist());

        // Empleado si ve stockFisico=1 y stockWeb=0
        mockMvc.perform(get("/api/v1/inventario/stock/PROD-409")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_EMPLEADO"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockWeb").value(0))
                .andExpect(jsonPath("$.stockFisico").value(1));

        // Intentar reservar 1 unidad por canal WEB cuando stockWeb=0 -> HTTP 409 Conflict
        String reservaWebJson = """
                {
                  "productoId": "PROD-409",
                  "cantidad": 1,
                  "canal": "WEB"
                }
                """;

        mockMvc.perform(post("/api/v1/inventario/reservar")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENTE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservaWebJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.productoId").value("PROD-409"))
                .andExpect(jsonPath("$.stockFisico").value(1))
                .andExpect(jsonPath("$.stockWeb").value(0))
                .andExpect(jsonPath("$.mensaje", containsString("preventa")));

        // Canal POS SI puede reservar la ultima unidad fisica
        String reservaPosJson = """
                {
                  "productoId": "PROD-409",
                  "cantidad": 1,
                  "canal": "POS"
                }
                """;

        mockMvc.perform(post("/api/v1/inventario/reservar")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_EMPLEADO")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservaPosJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockFisicoRestante").value(0))
                .andExpect(jsonPath("$.stockWebRestante").value(0));
    }

    @Test
    @DisplayName("GET /stock?ids=... devuelve disponibilidad web en bloque y escaneo caducidad respeta RBAC")
    void consultaBatchYEscaneoCaducidadConRbac() throws Exception {
        String fechaProxima = LocalDate.now().plusDays(10).toString();
        String loteJson = """
                {
                  "productoId": "PROD-EXP",
                  "nombreProducto": "Yogurt Proteico",
                  "numeroLote": "LOTE-EXP-1",
                  "cantidad": 5,
                  "fechaVencimiento": "%s"
                }
                """.formatted(fechaProxima);

        mockMvc.perform(post("/api/v1/inventario/lotes")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loteJson))
                .andExpect(status().isCreated());

        // Consulta batch publica
        mockMvc.perform(get("/api/v1/inventario/stock")
                        .param("ids", "PROD-EXP,PROD-INEXISTENTE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.PROD-EXP").value(4))
                .andExpect(jsonPath("$.PROD-INEXISTENTE").value(0));

        // EMPLEADO no puede disparar escaneo de caducidad (solo ADMIN o JEFE)
        mockMvc.perform(post("/api/v1/inventario/escanear-caducidad")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_EMPLEADO"))))
                .andExpect(status().isForbidden());

        // ADMIN dispara escaneo de caducidad y se envia alerta al puerto en memoria
        mockMvc.perform(post("/api/v1/inventario/escanear-caducidad")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalLotesProximosVencer").value(1))
                .andExpect(jsonPath("$.alertasEnviadas").value(1));

        assertEquals(1, caducidadNotificationAdapter.getAlertasEnviadas().size());
        assertEquals("PROD-EXP", caducidadNotificationAdapter.getAlertasEnviadas().get(0).productoId());
    }

    @Test
    @DisplayName("CognitoJwtAuthenticationConverter extrae roles desde cognito:groups")
    void cognitoConverterExtraeRoles() {
        Jwt jwt = Jwt.withTokenValue("token-prueba")
                .header("alg", "RS256")
                .subject("sub-123")
                .claim("email", "jefe@gymfood.com")
                .claim("cognito:groups", List.of("JEFE"))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        var auth = new CognitoJwtAuthenticationConverter().convert(jwt);
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_JEFE")));
    }
}
