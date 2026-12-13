package com.gymfood.inventario.domain.port.out;

import com.gymfood.inventario.domain.model.EstadoProductoCatalogo;

public interface CatalogoNotificationPort {

    void notificarEstadoProducto(String productoId, EstadoProductoCatalogo estado);
}
