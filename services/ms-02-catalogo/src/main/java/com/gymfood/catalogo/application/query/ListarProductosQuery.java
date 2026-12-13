package com.gymfood.catalogo.application.query;

import com.gymfood.catalogo.domain.model.CategoriaProducto;

/**
 * Query CQRS para listar productos con filtros y paginación.
 */
public record ListarProductosQuery(
        CategoriaProducto categoria,
        String q,
        boolean incluirAgotados,
        int page,
        int size
) {
}
