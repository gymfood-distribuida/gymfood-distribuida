package com.gymfood.inventario.domain.model;

import java.util.List;

public record ResumenEscaneoCaducidad(
        int totalLotesProximosVencer,
        int alertasEnviadas,
        int alertasFallidas,
        List<AlertaCaducidad> alertas
) {
}
