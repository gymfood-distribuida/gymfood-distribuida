package com.gymfood.catalogo.domain.exception;

import java.util.UUID;

/**
 * Excepción lanzada cuando no se encuentra un producto por su identificador.
 */
public class ProductoNotFoundException extends DomainException {

    public ProductoNotFoundException(UUID productoId) {
        super("PRODUCTO_NO_ENCONTRADO", "No existe un producto con id: " + productoId);
    }
}
