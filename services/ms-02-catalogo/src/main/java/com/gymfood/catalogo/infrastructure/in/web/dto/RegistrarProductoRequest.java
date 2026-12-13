package com.gymfood.catalogo.infrastructure.in.web.dto;

import com.gymfood.catalogo.domain.model.CategoriaProducto;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Payload de entrada para registrar o reactivar un producto en el catálogo.
 */
public record RegistrarProductoRequest(
        @NotBlank(message = "El nombre es obligatorio")
        String nombre,
        String descripcion,
        @NotNull(message = "La categoría es obligatoria")
        CategoriaProducto categoria,
        Map<String, Object> tablaNutricional,
        @NotNull(message = "El precioVenta es obligatorio")
        @DecimalMin(value = "0.00", message = "El precioVenta no puede ser negativo")
        BigDecimal precioVenta,
        @NotNull(message = "El costoAdquisicion es obligatorio")
        @DecimalMin(value = "0.00", message = "El costoAdquisicion no puede ser negativo")
        BigDecimal costoAdquisicion,
        String motivo
) {
}
