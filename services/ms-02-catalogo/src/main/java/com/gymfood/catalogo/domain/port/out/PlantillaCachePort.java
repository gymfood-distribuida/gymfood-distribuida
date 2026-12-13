package com.gymfood.catalogo.domain.port.out;

import com.gymfood.catalogo.domain.model.PlantillaProductoSnapshot;
import com.gymfood.catalogo.domain.model.Producto;

import java.util.List;
import java.util.function.Supplier;

/**
 * Puerto de salida para caché inteligente de plantillas maestras en Redis.
 */
public interface PlantillaCachePort {

    List<PlantillaProductoSnapshot> findAllOrLoad(Supplier<List<Producto>> loader);

    void evictAll();
}
