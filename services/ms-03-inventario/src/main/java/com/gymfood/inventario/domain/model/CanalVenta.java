package com.gymfood.inventario.domain.model;

/**
 * Canales de venta soportados para reglas de buffer omnicanal (RN-01).
 */
public enum CanalVenta {
    WEB,
    MOBILE,
    POS;

    public boolean aplicaBufferOmnicanal() {
        return this == WEB || this == MOBILE;
    }
}
