package com.gymfood.inventario.infrastructure.in.web.dto;

public record StockPublicoResponse(
        String productoId,
        int stockWeb,
        boolean tieneLotesProximosVencer
) {
}
