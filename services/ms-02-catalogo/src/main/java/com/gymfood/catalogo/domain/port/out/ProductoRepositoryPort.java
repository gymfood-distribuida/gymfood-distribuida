package com.gymfood.catalogo.domain.port.out;

import com.gymfood.catalogo.domain.model.CategoriaProducto;
import com.gymfood.catalogo.domain.model.Producto;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Puerto de salida para la persistencia de productos en DynamoDB.
 */
public interface ProductoRepositoryPort {

    Producto save(Producto producto);

    Optional<Producto> findById(UUID productoId);

    Optional<Producto> findByNombreNormalizado(String nombreNormalizado);

    List<Producto> findByCategoria(CategoriaProducto categoria);

    List<Producto> findAll();
}
