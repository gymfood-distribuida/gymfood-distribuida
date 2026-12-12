package com.gymfood.auth.domain.model;

public enum UserRole {
    CLIENTE,
    EMPLEADO,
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

    public boolean canInvite(UserRole target) {
        if (target == null || target == ADMIN || target == CLIENTE) {
            return false;
        }
        return switch (this) {
            case ADMIN -> target == JEFE || target == EMPLEADO;
            case JEFE -> target == EMPLEADO;
            default -> false;
        };
    }
}