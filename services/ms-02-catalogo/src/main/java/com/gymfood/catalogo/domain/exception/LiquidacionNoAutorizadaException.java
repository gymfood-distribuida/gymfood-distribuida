package com.gymfood.catalogo.domain.exception;

/**
 * Excepción lanzada cuando un usuario sin rol ADMIN intenta liquidar mercadería bajo costo.
 */
public class LiquidacionNoAutorizadaException extends DomainException {

    public LiquidacionNoAutorizadaException(String message) {
        super("LIQUIDACION_NO_AUTORIZADA", message);
    }
}
