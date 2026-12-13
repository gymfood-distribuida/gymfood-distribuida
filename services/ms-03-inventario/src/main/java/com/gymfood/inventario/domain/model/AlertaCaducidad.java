package com.gymfood.inventario.domain.model;

import java.time.LocalDate;

public record AlertaCaducidad(
        String productoId,
        String nombreProducto,
        String numeroLote,
        int cantidadDisponible,
        LocalDate fechaVencimiento,
        long diasRestantes
) {
}
