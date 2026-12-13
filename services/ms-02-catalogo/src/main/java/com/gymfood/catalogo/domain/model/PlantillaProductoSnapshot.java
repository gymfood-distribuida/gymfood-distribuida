package com.gymfood.catalogo.domain.model;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * Snapshot serializable de ficha maestra para caché de plantillas en Redis.
 */
public record PlantillaProductoSnapshot(
        UUID productoId,
        String nombre,
        String nombreNormalizado,
        String descripcion,
        CategoriaProducto categoria,
        Map<String, Object> tablaNutricional,
        BigDecimal ultimoPrecio,
        BigDecimal costoAdquisicion,
        EstadoProducto estado,
        String imagenKey
) {
}
