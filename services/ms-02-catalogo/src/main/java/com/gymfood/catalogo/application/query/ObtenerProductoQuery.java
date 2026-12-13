package com.gymfood.catalogo.application.query;

import java.util.UUID;

/**
 * Query CQRS para obtener el detalle de un producto por ID.
 */
public record ObtenerProductoQuery(UUID productoId) {
}
