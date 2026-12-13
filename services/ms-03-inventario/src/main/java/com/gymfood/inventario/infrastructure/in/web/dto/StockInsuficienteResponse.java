package com.gymfood.inventario.infrastructure.in.web.dto;

public record StockInsuficienteResponse(
        String productoId,
        int stockFisico,
        int stockWeb,
        String mensaje
) {
}
