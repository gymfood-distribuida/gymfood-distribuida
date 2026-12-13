package com.gymfood.catalogo.infrastructure.in.web.dto;

import com.gymfood.catalogo.domain.model.EstadoProducto;
import jakarta.validation.constraints.NotNull;

/**
 * Payload interno para actualizar el estado de un producto desde ms-03-inventario.
 */
public record CambiarEstadoRequest(
        @NotNull(message = "El estado es obligatorio")
        EstadoProducto estado
) {
}
