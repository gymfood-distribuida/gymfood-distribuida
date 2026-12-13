package com.gymfood.catalogo.domain.exception;

/**
 * Excepción base de dominio para el microservicio de catálogo.
 */
public abstract class DomainException extends RuntimeException {

    private final String errorCode;

    protected DomainException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
