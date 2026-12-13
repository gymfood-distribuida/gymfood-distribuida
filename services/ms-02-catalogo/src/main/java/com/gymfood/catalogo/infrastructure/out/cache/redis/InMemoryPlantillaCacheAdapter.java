package com.gymfood.catalogo.infrastructure.out.cache.redis;

import com.gymfood.catalogo.domain.model.PlantillaProductoSnapshot;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.port.out.PlantillaCachePort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Supplier;

/**
 * Adaptador en memoria de caché de plantillas para el perfil test sin Redis real.
 */
@Component
@Profile("test")
public class InMemoryPlantillaCacheAdapter implements PlantillaCachePort {

    private final Duration ttl;
    private volatile List<PlantillaProductoSnapshot> cached;
    private volatile Instant expiresAt;

    public InMemoryPlantillaCacheAdapter(
            @Value("${catalogo.cache.plantillas-ttl-minutes:60}") long ttlMinutes
    ) {
        this.ttl = Duration.ofMinutes(ttlMinutes);
    }

    @Override
    public synchronized List<PlantillaProductoSnapshot> findAllOrLoad(Supplier<List<Producto>> loader) {
        Instant now = Instant.now();
        if (cached != null && expiresAt != null && now.isBefore(expiresAt)) {
            return cached;
        }
        cached = PlantillaSnapshotConverter.fromProductos(loader.get());
        expiresAt = now.plus(ttl);
        return cached;
    }

    @Override
    public synchronized void evictAll() {
        cached = null;
        expiresAt = null;
    }
}
