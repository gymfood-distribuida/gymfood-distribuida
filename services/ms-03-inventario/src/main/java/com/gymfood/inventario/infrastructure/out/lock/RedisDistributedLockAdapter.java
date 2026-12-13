package com.gymfood.inventario.infrastructure.out.lock;

import com.gymfood.inventario.domain.exception.ConcurrenciaInventarioException;
import com.gymfood.inventario.domain.port.out.DistributedLockPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Candado distribuido en Redis mediante SET IF ABSENT (TTL 500 ms) con degradacion controlada
 * hacia bloqueo optimista (@Version) en PostgreSQL si Redis no responde.
 */
@Component
@ConditionalOnProperty(name = "inventario.lock.provider", havingValue = "redis", matchIfMissing = true)
public class RedisDistributedLockAdapter implements DistributedLockPort {

    private static final Logger log = LoggerFactory.getLogger(RedisDistributedLockAdapter.class);
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class
    );

    private final StringRedisTemplate redisTemplate;
    private final Duration ttl;
    private final int maxRetries;
    private final long retryDelayMs;

    public RedisDistributedLockAdapter(
            StringRedisTemplate redisTemplate,
            @Value("${inventario.lock.ttl-ms:500}") long ttlMs,
            @Value("${inventario.lock.max-retries:3}") int maxRetries,
            @Value("${inventario.lock.retry-delay-ms:50}") long retryDelayMs
    ) {
        this.redisTemplate = redisTemplate;
        this.ttl = Duration.ofMillis(ttlMs);
        this.maxRetries = maxRetries;
        this.retryDelayMs = retryDelayMs;
    }

    @Override
    public <T> T executeWithLock(String lockKey, Supplier<T> action) {
        String token = UUID.randomUUID().toString();
        boolean acquired = false;
        boolean redisDegraded = false;

        for (int intento = 0; intento <= maxRetries; intento++) {
            try {
                Boolean result = redisTemplate.opsForValue().setIfAbsent(lockKey, token, ttl);
                if (Boolean.TRUE.equals(result)) {
                    acquired = true;
                    break;
                }
                if (intento < maxRetries) {
                    dormirEntreReintentos();
                }
            } catch (Exception ex) {
                log.warn(
                        "Degradacion controlada de Redis para llave {}: {}. Continuando con bloqueo optimista (@Version) en PostgreSQL.",
                        lockKey, ex.getMessage()
                );
                redisDegraded = true;
                break;
            }
        }

        if (!acquired && !redisDegraded) {
            throw new ConcurrenciaInventarioException(
                    "No se pudo adquirir el candado de inventario para " + lockKey + " tras " + maxRetries + " reintentos."
            );
        }

        try {
            return action.get();
        } finally {
            if (acquired) {
                liberarCandado(lockKey, token);
            }
        }
    }

    private void liberarCandado(String lockKey, String token) {
        try {
            redisTemplate.execute(UNLOCK_SCRIPT, List.of(lockKey), token);
        } catch (Exception ex) {
            log.warn("No se pudo liberar el candado Redis {}: {}", lockKey, ex.getMessage());
        }
    }

    private void dormirEntreReintentos() {
        try {
            Thread.sleep(retryDelayMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
