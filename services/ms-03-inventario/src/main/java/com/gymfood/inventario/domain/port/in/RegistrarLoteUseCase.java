package com.gymfood.inventario.domain.port.in;

import com.gymfood.inventario.domain.model.LoteInventario;

import java.time.LocalDate;

public interface RegistrarLoteUseCase {

    LoteInventario registrarIngresoLote(RegistrarLoteCommand command);

    record RegistrarLoteCommand(
            String productoId,
            String nombreProducto,
            String numeroLote,
            int cantidad,
            LocalDate fechaVencimiento
    ) {
    }
}
