package com.gymfood.inventario;

import com.gymfood.inventario.domain.exception.ConcurrenciaInventarioException;
import com.gymfood.inventario.infrastructure.out.lock.RedisDistributedLockAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RedisDistributedLockAdapterTest {

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOps;
    private RedisDistributedLockAdapter lockAdapter;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        lockAdapter = new RedisDistributedLockAdapter(redisTemplate, 500L, 3, 5L);
    }

    @Test
    @DisplayName("Degradacion controlada: si Redis falla, continua ejecutando la operacion respaldada por BD")
    void degradacionControladaCuandoRedisFalla() {
        when(valueOps.setIfAbsent(eq("lock:inventario:PROD-1"), anyString(), eq(Duration.ofMillis(500))))
                .thenThrow(new RedisConnectionFailureException("Redis timeout"));

        AtomicBoolean accionEjecutada = new AtomicBoolean(false);
        String resultado = lockAdapter.executeWithLock("lock:inventario:PROD-1", () -> {
            accionEjecutada.set(true);
            return "RESERVA_OK";
        });

        assertTrue(accionEjecutada.get());
        assertEquals("RESERVA_OK", resultado);
    }

    @Test
    @DisplayName("Adquiere lock con TTL 500ms y lo libera en bloque finally")
    void adquiereYLiberaLockCorrectamente() {
        when(valueOps.setIfAbsent(eq("lock:inventario:PROD-2"), anyString(), eq(Duration.ofMillis(500))))
                .thenReturn(true);

        String resultado = lockAdapter.executeWithLock("lock:inventario:PROD-2", () -> "OK");

        assertEquals("OK", resultado);
        verify(redisTemplate, times(1)).execute(any(RedisScript.class), anyList(), anyString());
    }

    @Test
    @DisplayName("Si Redis esta activo pero el lock esta ocupado tras 3 reintentos, lanza ConcurrenciaInventarioException")
    void lanzaExcepcionCuandoLockPermaneceOcupado() {
        when(valueOps.setIfAbsent(eq("lock:inventario:PROD-3"), anyString(), eq(Duration.ofMillis(500))))
                .thenReturn(false);

        assertThrows(
                ConcurrenciaInventarioException.class,
                () -> lockAdapter.executeWithLock("lock:inventario:PROD-3", () -> "NO_DEBE_EJECUTAR")
        );

        verify(valueOps, times(4)).setIfAbsent(eq("lock:inventario:PROD-3"), anyString(), eq(Duration.ofMillis(500)));
    }
}
