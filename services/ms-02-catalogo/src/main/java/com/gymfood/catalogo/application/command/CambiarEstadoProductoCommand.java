package com.gymfood.catalogo.application.command;

import com.gymfood.catalogo.domain.model.EstadoProducto;

import java.util.UUID;

/**
 * Comando CQRS interno para cambiar el estado de un producto entre ACTIVO y AGOTADO_HISTORICO.
 */
public record CambiarEstadoProductoCommand(
        UUID productoId,
        EstadoProducto estado
) {
}
