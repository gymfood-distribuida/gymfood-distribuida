package com.gymfood.catalogo.infrastructure.in.web.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Payload para validar un descuento de caja según RN-03.
 */
public record ValidarPrecioRequest(
        @NotNull(message = "El productoId es obligatorio")
        UUID productoId,
        @NotNull(message = "El descuentoPorcentaje es obligatorio")
        @DecimalMin(value = "0.00", message = "El descuentoPorcentaje no puede ser negativo")
        @DecimalMax(value = "100.00", message = "El descuentoPorcentaje no puede exceder 100%")
        BigDecimal descuentoPorcentaje
) {
}
