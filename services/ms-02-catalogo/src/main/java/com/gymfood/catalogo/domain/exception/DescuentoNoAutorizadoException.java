package com.gymfood.catalogo.domain.exception;

/**
 * Excepción lanzada cuando personal operativo supera el descuento máximo permitido (RN-03).
 */
public class DescuentoNoAutorizadoException extends DomainException {

    public DescuentoNoAutorizadoException(String message) {
        super("DESCUENTO_NO_AUTORIZADO_RN03", message);
    }
}
