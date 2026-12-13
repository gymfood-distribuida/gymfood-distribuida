package com.gymfood.catalogo.application.dto;

import com.gymfood.catalogo.domain.model.CategoriaProducto;
import com.gymfood.catalogo.domain.model.EstadoProducto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * DTO de respuesta pública/administrativa de un producto del catálogo.
 */
public record ProductoResponse(
        UUID productoId,
        String nombre,
        String nombreNormalizado,
        String descripcion,
        CategoriaProducto categoria,
        Map<String, Object> tablaNutricional,
        BigDecimal precioVenta,
        BigDecimal costoAdquisicion,
        BigDecimal margenBruto,
        BigDecimal margenPorcentaje,
        EstadoProducto estado,
        String imagenKey,
        String imagenUrl,
        Instant creadoEn,
        Instant actualizadoEn
) {
}
