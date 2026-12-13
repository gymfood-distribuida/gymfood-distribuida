package com.gymfood.catalogo.application.dto;

import java.util.List;

/**
 * DTO paginado para listados del catálogo.
 */
public record PaginaProductosResponse(
        List<ProductoResponse> items,
        int page,
        int size,
        long totalItems,
        int totalPages
) {
}
