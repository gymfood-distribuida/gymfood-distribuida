package com.gymfood.inventario.infrastructure.in.web.dto;

import com.gymfood.inventario.domain.model.CanalVenta;
import com.gymfood.inventario.domain.model.DetalleLoteDescontado;
import com.gymfood.inventario.domain.model.ResultadoReserva;

import java.util.List;

public record ReservarStockResponse(
        String productoId,
        CanalVenta canal,
        int cantidadReservada,
        int stockFisicoRestante,
        int stockWebRestante,
        List<DetalleLoteDescontado> lotesDescontados
) {
    public static ReservarStockResponse fromDomain(ResultadoReserva resultado) {
        return new ReservarStockResponse(
                resultado.productoId(),
                resultado.canal(),
                resultado.cantidadReservada(),
                resultado.stockFisicoRestante(),
                resultado.stockWebRestante(),
                resultado.lotesDescontados()
        );
    }
}
