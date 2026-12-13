package com.gymfood.catalogo.application.dto;

import com.gymfood.catalogo.domain.model.CategoriaProducto;
import com.gymfood.catalogo.domain.model.EstadoProducto;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * DTO de sugerencia rápida desde caché Redis para autocompletado de productos.
 */
public record PlantillaProductoResponse(
        UUID productoId,
        String nombre,
        String descripcion,
        CategoriaProducto categoria,
        Map<String, Object> tablaNutricional,
        BigDecimal ultimoPrecio,
        BigDecimal costoAdquisicion,
        EstadoProducto estado,
        String imagenKey,
        String imagenUrl
) {
}
