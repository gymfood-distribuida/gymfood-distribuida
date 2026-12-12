package com.gymfood.auth.infrastructure.adapter.out.event;

import com.gymfood.auth.domain.model.UserRole;
import com.gymfood.auth.domain.port.out.InvitationNotificationPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Map;

/**
 * Envía el enlace de invitación a ms-08-notificaciones mediante canal interno autenticado.
 * Nunca registra el token ni el enlace completo en logs.
 */
public class InvitationNotificationHttpAdapter implements InvitationNotificationPort {

    private static final Logger log = LoggerFactory.getLogger(InvitationNotificationHttpAdapter.class);

    private final RestClient restClient;
    private final String dispatchUrl;
    private final String internalServiceKey;

    public InvitationNotificationHttpAdapter(
            RestClient.Builder builder,
            String dispatchUrl,
            String internalServiceKey
    ) {
        this.restClient = builder.build();
        this.dispatchUrl = dispatchUrl;
        this.internalServiceKey = internalServiceKey;
    }

    @Override
    public void sendInvitationLink(String recipientEmail, UserRole role, String invitationLink, Instant expiresAt) {
        try {
            restClient.post()
                    .uri(dispatchUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Internal-Service-Key", internalServiceKey)
                    .body(Map.of(
                            "recipientEmail", recipientEmail,
                            "role", role.name(),
                            "invitationLink", invitationLink,
                            "expiresAt", expiresAt.toString()
                    ))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("No se pudo despachar correo de invitación a {} (canal interno): {}", recipientEmail, ex.getMessage());
        }
    }
}