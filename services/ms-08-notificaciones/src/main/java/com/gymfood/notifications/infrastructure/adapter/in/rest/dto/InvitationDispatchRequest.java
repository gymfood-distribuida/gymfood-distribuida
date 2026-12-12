package com.gymfood.notifications.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * DTO de entrada para despacho interno de invitaciones desde ms-01-auth.
 * Redacta invitationLink en {@link #toString()}.
 */
public record InvitationDispatchRequest(
        @Email @NotBlank String recipientEmail,
        @NotBlank String role,
        @NotBlank String invitationLink,
        @NotBlank String expiresAt
) {
    @Override
    public String toString() {
        return "InvitationDispatchRequest[recipientEmail=" + recipientEmail
                + ", role=" + role
                + ", expiresAt=" + expiresAt
                + ", invitationLink=[REDACTED]]";
    }
}
