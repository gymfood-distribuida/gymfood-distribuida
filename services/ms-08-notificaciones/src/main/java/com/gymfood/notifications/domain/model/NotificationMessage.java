package com.gymfood.notifications.domain.model;

import com.gymfood.notifications.domain.event.NotificationRequestedEvent;

import java.time.LocalDateTime;

/**
 * Mensaje de notificación de dominio. Java puro (sin Spring ni clientes HTTP).
 * Patrón Factory Method: {@link #createWelcome(String, String, String, String)} y {@link #from(NotificationRequestedEvent)}.
 */
public record NotificationMessage(
        String event,
        String email,
        String fullName,
        String role,
        String message,
        String timestamp
) {
    /**
     * Factory Method de bienvenida a partir de un evento de dominio inmutable {@link NotificationRequestedEvent}.
     */
    public static NotificationMessage from(NotificationRequestedEvent requestedEvent) {
        return createWelcome(
                requestedEvent.email(),
                requestedEvent.fullName(),
                requestedEvent.role(),
                requestedEvent.message()
        );
    }

    /**
     * Factory Method de la bienvenida. Si no llega texto propio, arma el mensaje histórico de GymFood.
     * Un rol vacío queda en CLIENTE, igual que el contrato anterior.
     */
    public static NotificationMessage createWelcome(String email, String fullName, String role, String customMessage) {
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new IllegalArgumentException("Correo inválido");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        String resolvedRole = (role == null || role.isBlank()) ? "CLIENTE" : role;
        String text = (customMessage != null && !customMessage.isBlank())
                ? customMessage
                : "¡Bienvenido a GymFood, " + fullName + "! Tu cuenta (" + resolvedRole + ") está activa.";
        return new NotificationMessage(
                "USER_REGISTERED",
                email,
                fullName,
                resolvedRole,
                text,
                LocalDateTime.now().toString()
        );
    }
}
