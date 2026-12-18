package com.gymfood.notifications.application.service;

import com.gymfood.notifications.domain.model.InvitationDispatchResult;
import com.gymfood.notifications.domain.model.InvitationMessage;
import com.gymfood.notifications.domain.model.NotificationMessage;
import com.gymfood.notifications.domain.port.in.DispatchInvitationCommand;
import com.gymfood.notifications.domain.port.out.WebhookPort;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DispatchInvitationServiceTest {

    @Test
    void dispatchesHtmlInvitationThroughWebhookPortWithoutLeakingTokenInToString() {
        AtomicReference<InvitationMessage> captured = new AtomicReference<>();
        WebhookPort webhookPort = new WebhookPort() {
            @Override
            public String send(NotificationMessage message) {
                return null;
            }

            @Override
            public String sendInvitation(InvitationMessage invitation) {
                captured.set(invitation);
                return null;
            }
        };

        var service = new DispatchInvitationService(webhookPort);
        var command = new DispatchInvitationCommand(
                "  Jefe.Nuevo@GymFood.com ",
                "jefe",
                "https://app.gymfood.com/invitation/accept#token=super-secret-token",
                "2026-12-10T22:00:00Z"
        );

        InvitationDispatchResult result = service.dispatch(command);

        assertEquals("jefe.nuevo@gymfood.com", result.recipientEmail());
        assertEquals("JEFE", result.role());
        assertEquals("ENVIADO_A_N8N", result.status());
        assertNotNull(captured.get());
        assertTrue(captured.get().subject().contains("JEFE"));
        assertTrue(captured.get().htmlBody().contains("GYM<span style=\"color:#d91e2a;\">FOOD</span>"));
        assertTrue(captured.get().htmlBody().contains("https://app.gymfood.com/invitation/accept#token=super-secret-token"));
        assertFalse(command.toString().contains("super-secret-token"));
        assertFalse(captured.get().toString().contains("super-secret-token"));
    }
}
