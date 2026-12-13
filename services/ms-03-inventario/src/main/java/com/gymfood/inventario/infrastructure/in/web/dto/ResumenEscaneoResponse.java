package com.gymfood.inventario.infrastructure.in.web.dto;

import com.gymfood.inventario.domain.model.AlertaCaducidad;
import com.gymfood.inventario.domain.model.ResumenEscaneoCaducidad;

import java.util.List;

public record ResumenEscaneoResponse(
        int totalLotesProximosVencer,
        int alertasEnviadas,
        int alertasFallidas,
        List<AlertaCaducidad> alertas
) {
    public static ResumenEscaneoResponse fromDomain(ResumenEscaneoCaducidad resumen) {
        return new ResumenEscaneoResponse(
                resumen.totalLotesProximosVencer(),
                resumen.alertasEnviadas(),
                resumen.alertasFallidas(),
                resumen.alertas()
        );
    }
}
