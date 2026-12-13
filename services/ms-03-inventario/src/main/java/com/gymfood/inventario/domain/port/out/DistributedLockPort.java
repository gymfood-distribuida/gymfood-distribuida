package com.gymfood.inventario.domain.port.out;

import java.util.function.Supplier;

public interface DistributedLockPort {

    <T> T executeWithLock(String lockKey, Supplier<T> action);
}
