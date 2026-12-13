package com.gymfood.inventario.infrastructure.in.web.dto;

import com.gymfood.inventario.domain.model.EstadoLote;
import com.gymfood.inventario.domain.model.LoteInventario;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record LoteResponse(
        UUID loteId,
        String productoId,
        String nombreProducto,
        String numeroLote,
        int cantidadInicial,
        int cantidadDisponible,
        LocalDate fechaVencimiento,
        Instant fechaIngreso,
        EstadoLote estado
) {
    public static LoteResponse fromDomain(LoteInventario lote) {
        return new LoteResponse(
                lote.getLoteId(),
                lote.getProductoId(),
                lote.getNombreProducto(),
                lote.getNumeroLote(),
                lote.getCantidadInicial(),
                lote.getCantidadDisponible(),
                lote.getFechaVencimiento(),
                lote.getFechaIngreso(),
                lote.getEstado()
        );
    }
}
