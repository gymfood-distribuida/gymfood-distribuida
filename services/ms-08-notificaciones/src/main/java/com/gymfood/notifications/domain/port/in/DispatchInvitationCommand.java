package com.gymfood.notifications.domain.port.in;

/**
 * Comando de entrada para despachar una invitación por correo vía webhook.
 * Redacta invitationLink en {@link #toString()}.
 */
public record DispatchInvitationCommand(
        String recipientEmail,
        String role,
        String invitationLink,
        String expiresAt
) {
    @Override
    public String toString() {
        return "DispatchInvitationCommand[recipientEmail=" + recipientEmail
                + ", role=" + role
                + ", expiresAt=" + expiresAt
                + ", invitationLink=[REDACTED]]";
    }
}
