package com.gymfood.catalogo.infrastructure.in.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Payload para actualizar precio y costo opcional de un producto.
 */
public record ActualizarPrecioRequest(
        @NotNull(message = "El precioVenta es obligatorio")
        @DecimalMin(value = "0.00", message = "El precioVenta no puede ser negativo")
        BigDecimal precioVenta,
        @DecimalMin(value = "0.00", message = "El costoAdquisicion no puede ser negativo")
        BigDecimal costoAdquisicion,
        String motivo
) {
}
