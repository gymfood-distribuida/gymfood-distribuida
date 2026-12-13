package com.gymfood.catalogo.domain.exception;

/**
 * Excepción lanzada cuando un archivo multimedia incumple formato o tamaño permitido.
 */
public class ArchivoInvalidoException extends DomainException {

    public ArchivoInvalidoException(String message) {
        super("ARCHIVO_INVALIDO", message);
    }
}
