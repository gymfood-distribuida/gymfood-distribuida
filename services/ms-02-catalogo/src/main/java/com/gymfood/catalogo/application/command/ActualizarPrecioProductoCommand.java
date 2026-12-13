package com.gymfood.catalogo.application.command;

import com.gymfood.catalogo.domain.model.RolUsuario;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/**
 * Comando CQRS para actualizar precio de venta (y opcionalmente costo) validando RF-03.
 */
public record ActualizarPrecioProductoCommand(
        UUID productoId,
        BigDecimal precioVenta,
        BigDecimal costoAdquisicion,
        String motivo,
        Set<RolUsuario> rolesUsuario
) {
}
