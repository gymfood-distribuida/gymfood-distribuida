package com.gymfood.notifications.domain.model;

/**
 * Resultado seguro del despacho de invitación. Nunca contiene enlace ni token.
 */
public record InvitationDispatchResult(
        String recipientEmail,
        String role,
        String status,
        String expiresAt
) {}
