package com.gymfood.catalogo.application.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO de respuesta de validación de precio/descuento según RN-03.
 */
public record ValidacionPrecioResponse(
        UUID productoId,
        BigDecimal precioOriginal,
        BigDecimal descuentoPorcentaje,
        BigDecimal precioFinal,
        BigDecimal margenBrutoFinal,
        BigDecimal margenPorcentajeFinal,
        boolean margenPositivo,
        boolean aprobado
) {
}
