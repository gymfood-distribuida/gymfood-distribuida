package com.gymfood.catalogo.application;

import com.gymfood.catalogo.application.command.CambiarEstadoProductoCommand;
import com.gymfood.catalogo.application.command.CambiarEstadoProductoCommandHandler;
import com.gymfood.catalogo.application.command.ImagenArchivoCommandData;
import com.gymfood.catalogo.application.command.RegistrarProductoCommand;
import com.gymfood.catalogo.application.command.RegistrarProductoCommandHandler;
import com.gymfood.catalogo.application.dto.PlantillaProductoResponse;
import com.gymfood.catalogo.application.dto.ProductoMapper;
import com.gymfood.catalogo.application.dto.ProductoResponse;
import com.gymfood.catalogo.application.query.BuscarPlantillasQuery;
import com.gymfood.catalogo.application.query.BuscarPlantillasQueryHandler;
import com.gymfood.catalogo.domain.model.CategoriaProducto;
import com.gymfood.catalogo.domain.model.EstadoProducto;
import com.gymfood.catalogo.domain.model.RolUsuario;
import com.gymfood.catalogo.domain.service.MarginPolicyService;
import com.gymfood.catalogo.infrastructure.out.cache.redis.InMemoryPlantillaCacheAdapter;
import com.gymfood.catalogo.infrastructure.out.persistence.dynamodb.InMemoryProductoRepositoryAdapter;
import com.gymfood.catalogo.infrastructure.out.storage.s3.InMemoryMediaStorageAdapter;
import com.gymfood.catalogo.infrastructure.out.storage.s3.S3UrlResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogoCqrsHandlersTest {

    private InMemoryProductoRepositoryAdapter repository;
    private InMemoryPlantillaCacheAdapter plantillaCache;
    private RegistrarProductoCommandHandler registrarHandler;
    private CambiarEstadoProductoCommandHandler cambiarEstadoHandler;
    private BuscarPlantillasQueryHandler buscarPlantillasHandler;

    @BeforeEach
    void setUp() {
        repository = new InMemoryProductoRepositoryAdapter();
        S3UrlResolver urlResolver = new S3UrlResolver("test-bucket");
        InMemoryMediaStorageAdapter mediaStorage = new InMemoryMediaStorageAdapter(urlResolver);
        plantillaCache = new InMemoryPlantillaCacheAdapter(60);
        ProductoMapper mapper = new ProductoMapper(mediaStorage);
        MarginPolicyService marginPolicyService = new MarginPolicyService();

        registrarHandler = new RegistrarProductoCommandHandler(
                repository, mediaStorage, plantillaCache, marginPolicyService, mapper
        );
        cambiarEstadoHandler = new CambiarEstadoProductoCommandHandler(
                repository, plantillaCache, mapper
        );
        buscarPlantillasHandler = new BuscarPlantillasQueryHandler(
                plantillaCache, repository, mapper
        );
    }

    @Test
    void deberiaConsultarPlantillasAgotadasYReactivarProductoLimpio() {
        ProductoResponse creado = registrarHandler.handle(new RegistrarProductoCommand(
                "Creatina Gold 300g",
                "Creatina monohidratada",
                CategoriaProducto.CREATINAS,
                Map.of("dosis", "5g"),
                new BigDecimal("110.00"),
                new BigDecimal("70.00"),
                null,
                new ImagenArchivoCommandData("creatina.png", "image/png", new byte[]{10, 20, 30}),
                Set.of(RolUsuario.JEFE)
        ));
        assertThat(creado.imagenUrl()).startsWith("https://test-bucket.s3.amazonaws.com/productos/");

        cambiarEstadoHandler.handle(new CambiarEstadoProductoCommand(
                creado.productoId(),
                EstadoProducto.AGOTADO_HISTORICO
        ));

        List<PlantillaProductoResponse> plantillas = buscarPlantillasHandler.handle(new BuscarPlantillasQuery("creatina"));
        assertThat(plantillas).hasSize(1);
        assertThat(plantillas.getFirst().estado()).isEqualTo(EstadoProducto.AGOTADO_HISTORICO);
        assertThat(plantillas.getFirst().ultimoPrecio()).isEqualByComparingTo("110.00");

        ProductoResponse reactivado = registrarHandler.handle(new RegistrarProductoCommand(
                "  Creatina   Gold 300g ",
                "Creatina monohidratada nueva edición",
                CategoriaProducto.CREATINAS,
                Map.of("dosis", "5g", "pureza", "99.9%"),
                new BigDecimal("125.00"),
                new BigDecimal("75.00"),
                null,
                null,
                Set.of(RolUsuario.EMPLEADO)
        ));

        assertThat(reactivado.productoId()).isEqualTo(creado.productoId());
        assertThat(reactivado.estado()).isEqualTo(EstadoProducto.ACTIVO);
        assertThat(reactivado.margenBruto()).isEqualByComparingTo("50.00");
        assertThat(reactivado.margenPorcentaje()).isEqualByComparingTo("40.00");
        assertThat(reactivado.imagenKey()).isEqualTo(creado.imagenKey());
    }
}
