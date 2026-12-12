package com.gymfood.notifications.domain.model;

/** Registro ya despachado, listo para el historial que consume el frontend. */
public record NotificationRecord(
        String event,
        String email,
        String fullName,
        String role,
        String message,
        String timestamp,
        String status
) {}
