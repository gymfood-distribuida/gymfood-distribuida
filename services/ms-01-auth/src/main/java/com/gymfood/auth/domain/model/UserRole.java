package com.gymfood.auth.domain.model;

/**
 * Roles de cuenta. CLIENTE y JEFE son los roles de negocio pedidos por el dominio.
 * ADMIN se conserva porque el frontend actual lo envía para el panel del jefe.
 */
public enum UserRole {
    CLIENTE,
    JEFE,
    ADMIN;

    public static UserRole from(String raw) {
        if (raw == null || raw.isBlank()) {
            return CLIENTE;
        }
        try {
            return UserRole.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Rol no soportado: " + raw);
        }
    }
}
