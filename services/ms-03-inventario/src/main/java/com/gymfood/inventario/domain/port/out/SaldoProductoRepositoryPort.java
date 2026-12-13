package com.gymfood.inventario.domain.port.out;

import com.gymfood.inventario.domain.model.SaldoProducto;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SaldoProductoRepositoryPort {

    Optional<SaldoProducto> findByProductoId(String productoId);

    List<SaldoProducto> findByProductoIdIn(Collection<String> productoIds);

    SaldoProducto save(SaldoProducto saldo);
}
