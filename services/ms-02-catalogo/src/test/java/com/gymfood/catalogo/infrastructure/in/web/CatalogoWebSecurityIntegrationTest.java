package com.gymfood.catalogo.infrastructure.in.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymfood.catalogo.infrastructure.out.cache.redis.InMemoryPlantillaCacheAdapter;
import com.gymfood.catalogo.infrastructure.out.persistence.dynamodb.InMemoryProductoRepositoryAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class CatalogoWebSecurityIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private InMemoryProductoRepositoryAdapter repository;

    @Autowired
    private InMemoryPlantillaCacheAdapter plantillaCache;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
        repository.clear();
        plantillaCache.evictAll();
    }

    @Test
    void deberiaRetornar422AnteMargenNegativoSinLiquidacionYAprobarAdminConLiquidacion() throws Exception {
        String payloadSinLiquidacion = """
                {
                  "nombre": "Whey Isolate 2lb",
                  "descripcion": "Proteína aislada",
                  "categoria": "PROTEINAS",
                  "precioVenta": 80.00,
                  "costoAdquisicion": 100.00
                }
                """;

        mockMvc.perform(post("/api/v1/catalogo/productos")
                        .with(user("jefe").roles("JEFE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadSinLiquidacion))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.error").value("MARGEN_NEGATIVO"))
                .andExpect(jsonPath("$.costoAdquisicion").value(100.0))
                .andExpect(jsonPath("$.precioPropuesto").value(80.0))
                .andExpect(jsonPath("$.perdidaProyectada").value(20.0));

        String payloadLiquidacion = """
                {
                  "nombre": "Whey Isolate 2lb",
                  "descripcion": "Proteína aislada",
                  "categoria": "PROTEINAS",
                  "precioVenta": 80.00,
                  "costoAdquisicion": 100.00,
                  "motivo": "LIQUIDACION_MERCADERIA"
                }
                """;

        mockMvc.perform(post("/api/v1/catalogo/productos")
                        .with(user("jefe").roles("JEFE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadLiquidacion))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/catalogo/productos")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadLiquidacion))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imagenUrl").value("https://test-catalogo-media.s3.amazonaws.com/defaults/proteina.png"))
                .andExpect(jsonPath("$.margenBruto").value(-20.0));
    }

    @Test
    void deberiaBloquearDescuentoMayorAl5PorCientoParaEmpleadoYProtegerEndpointInterno() throws Exception {
        String createPayload = """
                {
                  "nombre": "Pre Entreno Nitro",
                  "descripcion": "Energía explosiva",
                  "categoria": "PRE_ENTRENOS",
                  "precioVenta": 100.00,
                  "costoAdquisicion": 65.00
                }
                """;

        String responseBody = mockMvc.perform(post("/api/v1/catalogo/productos")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String productoId = objectMapper.readTree(responseBody).get("productoId").asText();

        String validarExcedido = String.format("{\"productoId\":\"%s\",\"descuentoPorcentaje\":8.00}", productoId);
        mockMvc.perform(post("/api/v1/catalogo/validar-precio")
                        .with(user("cajero").roles("EMPLEADO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validarExcedido))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("DESCUENTO_NO_AUTORIZADO_RN03"));

        mockMvc.perform(patch("/api/internal/catalogo/productos/" + productoId + "/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"AGOTADO_HISTORICO\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch("/api/internal/catalogo/productos/" + productoId + "/estado")
                        .header("X-Internal-Key", "test-internal-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"AGOTADO_HISTORICO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("AGOTADO_HISTORICO"));

        mockMvc.perform(get("/api/v1/catalogo/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));

        mockMvc.perform(get("/api/v1/catalogo/plantillas")
                        .with(user("empleado").roles("EMPLEADO"))
                        .param("q", "nitro"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("AGOTADO_HISTORICO"))
                .andExpect(jsonPath("$[0].imagenUrl").value("https://test-catalogo-media.s3.amazonaws.com/defaults/pre-entreno.png"));
    }
}
