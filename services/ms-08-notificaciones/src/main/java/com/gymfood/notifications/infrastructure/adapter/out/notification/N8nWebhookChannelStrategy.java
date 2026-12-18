package com.gymfood.notifications.infrastructure.adapter.out.notification;

import com.gymfood.notifications.domain.model.NotificationMessage;
import com.gymfood.notifications.domain.port.out.NotificationChannelStrategy;
import com.gymfood.notifications.domain.port.out.WebhookPort;

/** Strategy concreta del canal n8n. El texto de estado es el mismo que consumía el frontend. */
public class N8nWebhookChannelStrategy implements NotificationChannelStrategy {

    private final WebhookPort webhookPort;

    public N8nWebhookChannelStrategy(WebhookPort webhookPort) {
        this.webhookPort = webhookPort;
    }

    @Override
    public String channel() {
        return "n8n-webhook";
    }

    @Override
    public String deliver(NotificationMessage message) {
        String error = webhookPort.send(message);
        if (error == null) {
            return "ENVIADO_A_N8N";
        }
        return "N8N_INACTIVO_O_EN_TEST (" + error + ")";
    }
}
