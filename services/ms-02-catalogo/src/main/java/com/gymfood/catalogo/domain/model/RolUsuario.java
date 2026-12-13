package com.gymfood.catalogo.domain.model;

/**
 * Roles de usuario reconocidos por las políticas de negocio del catálogo.
 */
public enum RolUsuario {
    ADMIN,
    JEFE,
    EMPLEADO,
    CAJERO,
    CLIENTE;

    public boolean esOperativo() {
        return this == EMPLEADO || this == CAJERO;
    }
}
