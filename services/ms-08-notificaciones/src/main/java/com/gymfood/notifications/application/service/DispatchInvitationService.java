package com.gymfood.notifications.application.service;

import com.gymfood.notifications.domain.model.InvitationDispatchResult;
import com.gymfood.notifications.domain.model.InvitationMessage;
import com.gymfood.notifications.domain.port.in.DispatchInvitationCommand;
import com.gymfood.notifications.domain.port.in.DispatchInvitationUseCase;
import com.gymfood.notifications.domain.port.out.WebhookPort;

/**
 * Despacha invitaciones hacia n8n sin persistir ni registrar enlaces con token en el historial en memoria.
 */
public final class DispatchInvitationService implements DispatchInvitationUseCase {

    private final WebhookPort webhookPort;

    public DispatchInvitationService(WebhookPort webhookPort) {
        this.webhookPort = webhookPort;
    }

    @Override
    public InvitationDispatchResult dispatch(DispatchInvitationCommand command) {
        InvitationMessage message = InvitationMessage.create(
                command.recipientEmail(),
                command.role(),
                command.invitationLink(),
                command.expiresAt()
        );

        String error = webhookPort.sendInvitation(message);
        String status = (error == null)
                ? "ENVIADO_A_N8N"
                : "N8N_INACTIVO_O_EN_TEST (" + error + ")";

        return new InvitationDispatchResult(
                message.recipientEmail(),
                message.role(),
                status,
                message.expiresAt()
        );
    }
}
