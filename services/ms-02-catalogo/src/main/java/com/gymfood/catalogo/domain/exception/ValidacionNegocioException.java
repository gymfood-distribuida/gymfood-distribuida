package com.gymfood.catalogo.domain.exception;

/**
 * Excepción genérica de validación de reglas de negocio.
 */
public class ValidacionNegocioException extends DomainException {

    public ValidacionNegocioException(String message) {
        super("VALIDACION_NEGOCIO", message);
    }
}
