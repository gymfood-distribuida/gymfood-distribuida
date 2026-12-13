package com.gymfood.inventario.domain.model;

import java.time.LocalDate;
import java.util.UUID;

public record DetalleLoteDescontado(
        UUID loteId,
        String numeroLote,
        int cantidadDescontada,
        LocalDate fechaVencimiento
) {
}
