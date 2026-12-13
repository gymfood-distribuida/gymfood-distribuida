package com.gymfood.inventario.infrastructure.in.web.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record RegistrarLoteRequest(
        @NotBlank(message = "productoId es obligatorio")
        String productoId,

        @NotBlank(message = "nombreProducto es obligatorio")
        String nombreProducto,

        @NotBlank(message = "numeroLote es obligatorio")
        String numeroLote,

        @NotNull(message = "cantidad es obligatoria")
        @Min(value = 1, message = "cantidad debe ser mayor a cero")
        Integer cantidad,

        @NotNull(message = "fechaVencimiento es obligatoria")
        @FutureOrPresent(message = "fechaVencimiento no puede estar en el pasado")
        LocalDate fechaVencimiento
) {
}
