package com.gymfood.catalogo.domain.exception;

/**
 * Excepción lanzada cuando ya existe un producto ACTIVO con el mismo nombre normalizado.
 */
public class ProductoDuplicadoException extends DomainException {

    public ProductoDuplicadoException(String nombre) {
        super("PRODUCTO_DUPLICADO", "Ya existe un producto activo con el nombre: " + nombre);
    }
}
