package com.gymfood.notifications.domain.event;

/** Evento inmutable que describe una bienvenida solicitada. */
public record NotificationRequestedEvent(
        String email,
        String fullName,
        String role,
        String message
) {}
