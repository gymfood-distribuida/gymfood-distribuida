package com.gymfood.inventario.infrastructure.out.lock;

import com.gymfood.inventario.domain.exception.ConcurrenciaInventarioException;
import com.gymfood.inventario.domain.port.out.DistributedLockPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Adaptador de candado en memoria para pruebas sin Redis externo.
 */
@Component
@ConditionalOnProperty(name = "inventario.lock.provider", havingValue = "memory")
public class InMemoryDistributedLockAdapter implements DistributedLockPort {

    private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    @Override
    public <T> T executeWithLock(String lockKey, Supplier<T> action) {
        ReentrantLock lock = locks.computeIfAbsent(lockKey, k -> new ReentrantLock());
        boolean acquired = false;
        try {
            acquired = lock.tryLock(500, TimeUnit.MILLISECONDS);
            if (!acquired) {
                throw new ConcurrenciaInventarioException("Candado en memoria ocupado para " + lockKey);
            }
            return action.get();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ConcurrenciaInventarioException("Interrupcion esperando candado para " + lockKey);
        } finally {
            if (acquired) {
                lock.unlock();
            }
        }
    }
}
