package com.gymfood.inventario.domain.model;

public record StockProductoView(
        String productoId,
        int stockWeb,
        boolean tieneLotesProximosVencer,
        Integer stockFisico
) {
}
