package com.gymfood.inventario.infrastructure.in.web.dto;

public record StockStaffResponse(
        String productoId,
        int stockWeb,
        boolean tieneLotesProximosVencer,
        int stockFisico
) {
}
