package com.gymfood.inventario.domain.model;

import java.util.List;

public record ResultadoReserva(
        String productoId,
        CanalVenta canal,
        int cantidadReservada,
        int stockFisicoRestante,
        int stockWebRestante,
        List<DetalleLoteDescontado> lotesDescontados
) {
}
