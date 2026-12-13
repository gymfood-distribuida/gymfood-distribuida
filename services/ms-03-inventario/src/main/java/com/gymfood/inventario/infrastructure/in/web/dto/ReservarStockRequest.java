package com.gymfood.inventario.infrastructure.in.web.dto;

import com.gymfood.inventario.domain.model.CanalVenta;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ReservarStockRequest(
        @NotBlank(message = "productoId es obligatorio")
        String productoId,

        @NotNull(message = "cantidad es obligatoria")
        @Min(value = 1, message = "cantidad debe ser mayor a cero")
        Integer cantidad,

        @NotNull(message = "canal es obligatorio (WEB, MOBILE o POS)")
        CanalVenta canal
) {
}
