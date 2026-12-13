package com.gymfood.catalogo.infrastructure.out.persistence.dynamodb;

import com.gymfood.catalogo.domain.model.CategoriaProducto;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.port.out.ProductoRepositoryPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Adaptador en memoria para pruebas unitarias e integración sin DynamoDB real.
 */
@Repository
@Profile("test")
public class InMemoryProductoRepositoryAdapter implements ProductoRepositoryPort {

    private final Map<UUID, Producto> store = new ConcurrentHashMap<>();

    @Override
    public Producto save(Producto producto) {
        store.put(producto.getProductoId(), producto);
        return producto;
    }

    @Override
    public Optional<Producto> findById(UUID productoId) {
        return Optional.ofNullable(store.get(productoId));
    }

    @Override
    public Optional<Producto> findByNombreNormalizado(String nombreNormalizado) {
        return store.values().stream()
                .filter(p -> p.getNombreNormalizado().equals(nombreNormalizado))
                .findFirst();
    }

    @Override
    public List<Producto> findByCategoria(CategoriaProducto categoria) {
        return store.values().stream()
                .filter(p -> p.getCategoria() == categoria)
                .toList();
    }

    @Override
    public List<Producto> findAll() {
        return new ArrayList<>(store.values());
    }

    public void clear() {
        store.clear();
    }
}
