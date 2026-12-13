package com.gymfood.catalogo.application.query;

import com.gymfood.catalogo.domain.model.RolUsuario;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/**
 * Query CQRS para validar un descuento propuesto según la regla RN-03.
 */
public record ValidarPrecioQuery(
        UUID productoId,
        BigDecimal descuentoPorcentaje,
        Set<RolUsuario> rolesUsuario
) {
}
