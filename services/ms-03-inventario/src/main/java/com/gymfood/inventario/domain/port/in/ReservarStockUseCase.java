package com.gymfood.inventario.domain.port.in;

import com.gymfood.inventario.domain.model.CanalVenta;
import com.gymfood.inventario.domain.model.ResultadoReserva;

public interface ReservarStockUseCase {

    ResultadoReserva reservarStock(ReservarStockCommand command);

    record ReservarStockCommand(
            String productoId,
            int cantidad,
            CanalVenta canal
    ) {
    }
}
