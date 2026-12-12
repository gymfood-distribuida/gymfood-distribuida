package com.gymfood.notifications.domain.port.out;

import com.gymfood.notifications.domain.model.InvitationMessage;
import com.gymfood.notifications.domain.model.NotificationMessage;

/**
 * Puerto de salida (DIP) hacia un webhook.
 * Devuelve null si el envío fue aceptado, o el mensaje de error si el destino no respondió.
 */
public interface WebhookPort {
    String send(NotificationMessage message);

    String sendInvitation(InvitationMessage invitation);
}
