package com.gymfood.inventario.domain.exception;

/**
 * Error de contención al adquirir el candado distribuido o en colisión de concurrencia.
 */
public class ConcurrenciaInventarioException extends RuntimeException {

    public ConcurrenciaInventarioException(String message) {
        super(message);
    }
}
