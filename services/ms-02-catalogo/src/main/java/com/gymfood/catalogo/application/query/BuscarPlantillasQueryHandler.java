package com.gymfood.catalogo.application.query;

import com.gymfood.catalogo.application.dto.PlantillaProductoResponse;
import com.gymfood.catalogo.application.dto.ProductoMapper;
import com.gymfood.catalogo.domain.model.PlantillaProductoSnapshot;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.port.out.PlantillaCachePort;
import com.gymfood.catalogo.domain.port.out.ProductoRepositoryPort;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Query Handler CQRS para sugerencias rápidas de fichas maestras (ACTIVO y AGOTADO_HISTORICO).
 */
@Service
public class BuscarPlantillasQueryHandler {

    private final PlantillaCachePort plantillaCache;
    private final ProductoRepositoryPort productoRepository;
    private final ProductoMapper productoMapper;

    public BuscarPlantillasQueryHandler(
            PlantillaCachePort plantillaCache,
            ProductoRepositoryPort productoRepository,
            ProductoMapper productoMapper
    ) {
        this.plantillaCache = plantillaCache;
        this.productoRepository = productoRepository;
        this.productoMapper = productoMapper;
    }

    public List<PlantillaProductoResponse> handle(BuscarPlantillasQuery query) {
        List<PlantillaProductoSnapshot> plantillas = plantillaCache.findAllOrLoad(productoRepository::findAll);

        String terminoNormalizado = query.q() != null && !query.q().isBlank()
                ? Producto.normalizarNombre(query.q())
                : null;
        String terminoLower = query.q() != null && !query.q().isBlank()
                ? query.q().trim().toLowerCase(Locale.ROOT)
                : null;

        return plantillas.stream()
                .filter(p -> coincide(p, terminoNormalizado, terminoLower))
                .sorted(Comparator.comparing(PlantillaProductoSnapshot::nombre, String.CASE_INSENSITIVE_ORDER))
                .map(productoMapper::toPlantillaResponse)
                .toList();
    }

    private boolean coincide(PlantillaProductoSnapshot p, String terminoNormalizado, String terminoLower) {
        if (terminoNormalizado == null) {
            return true;
        }
        if (p.nombreNormalizado() != null && p.nombreNormalizado().contains(terminoNormalizado)) {
            return true;
        }
        if (p.descripcion() != null && p.descripcion().toLowerCase(Locale.ROOT).contains(terminoLower)) {
            return true;
        }
        return p.categoria() != null && p.categoria().name().toLowerCase(Locale.ROOT).contains(terminoLower);
    }
}
