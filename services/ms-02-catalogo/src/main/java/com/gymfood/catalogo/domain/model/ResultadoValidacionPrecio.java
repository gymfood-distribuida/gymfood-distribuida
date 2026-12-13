package com.gymfood.catalogo.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Resultado de validar un descuento en caja sobre un producto (RN-03).
 */
public record ResultadoValidacionPrecio(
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
