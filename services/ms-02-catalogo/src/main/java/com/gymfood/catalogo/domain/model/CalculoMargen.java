package com.gymfood.catalogo.domain.model;

import java.math.BigDecimal;

/**
 * Objeto de valor con el resultado del cálculo de rentabilidad.
 */
public record CalculoMargen(
        BigDecimal margenBruto,
        BigDecimal margenPorcentaje
) {
}
