package com.gymfood.inventario.domain.port.out;

import com.gymfood.inventario.domain.model.AlertaCaducidad;

public interface CaducidadNotificationPort {

    void enviarAlertaCaducidad(AlertaCaducidad alerta);
}
