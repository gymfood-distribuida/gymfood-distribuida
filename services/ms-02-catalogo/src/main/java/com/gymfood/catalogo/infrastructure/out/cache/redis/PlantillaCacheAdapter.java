package com.gymfood.catalogo.infrastructure.out.cache.redis;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymfood.catalogo.domain.model.PlantillaProductoSnapshot;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.port.out.PlantillaCachePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

/**
 * Adaptador Redis para caché inteligente de plantillas maestras (TTL 60 min).
 */
@Component
@Profile("!test")
public class PlantillaCacheAdapter implements PlantillaCachePort {

    private static final Logger log = LoggerFactory.getLogger(PlantillaCacheAdapter.class);
    public static final String CACHE_KEY = "catalogo:plantillas";
    private static final TypeReference<List<PlantillaProductoSnapshot>> LIST_TYPE_REF = new TypeReference<>() {
    };

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration ttl;

    public PlantillaCacheAdapter(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            @Value("${catalogo.cache.plantillas-ttl-minutes:60}") long ttlMinutes
    ) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.ttl = Duration.ofMinutes(ttlMinutes);
    }

    @Override
    public List<PlantillaProductoSnapshot> findAllOrLoad(Supplier<List<Producto>> loader) {
        try {
            String cachedJson = redisTemplate.opsForValue().get(CACHE_KEY);
            if (cachedJson != null && !cachedJson.isBlank()) {
                return objectMapper.readValue(cachedJson, LIST_TYPE_REF);
            }
        } catch (Exception ex) {
            log.warn("No se pudo leer la caché Redis de plantillas; consultando origen.", ex);
        }

        List<PlantillaProductoSnapshot> snapshots = PlantillaSnapshotConverter.fromProductos(loader.get());
        try {
            String json = objectMapper.writeValueAsString(snapshots);
            redisTemplate.opsForValue().set(CACHE_KEY, json, ttl);
        } catch (JsonProcessingException | RuntimeException ex) {
            log.warn("No se pudo almacenar la caché Redis de plantillas.", ex);
        }
        return snapshots;
    }

    @Override
    public void evictAll() {
        try {
            redisTemplate.delete(CACHE_KEY);
        } catch (RuntimeException ex) {
            log.warn("No se pudo invalidar la caché Redis de plantillas.", ex);
        }
    }
}
