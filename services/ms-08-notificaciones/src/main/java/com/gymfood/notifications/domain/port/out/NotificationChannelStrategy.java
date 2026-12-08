package com.gymfood.notifications.domain.port.out;

import com.gymfood.notifications.domain.model.NotificationMessage;

/**
 * Strategy (OCP): canal de despacho. Se inyecta como {@code List<NotificationChannelStrategy>}
 * para sumar canales (otro webhook, correo, SMS) sin tocar el caso de uso.
 * El String de retorno es el estado que ve el cliente (ENVIADO_A_N8N o N8N_INACTIVO_O_EN_TEST).
 */
public interface NotificationChannelStrategy {
    String channel();
    String deliver(NotificationMessage message);
}
