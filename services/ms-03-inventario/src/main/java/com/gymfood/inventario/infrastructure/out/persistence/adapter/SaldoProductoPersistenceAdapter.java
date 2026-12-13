package com.gymfood.inventario.infrastructure.out.persistence.adapter;

import com.gymfood.inventario.domain.model.SaldoProducto;
import com.gymfood.inventario.domain.port.out.SaldoProductoRepositoryPort;
import com.gymfood.inventario.infrastructure.out.persistence.entity.SaldoProductoJpaEntity;
import com.gymfood.inventario.infrastructure.out.persistence.repository.SpringDataSaldoProductoRepository;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Component
public class SaldoProductoPersistenceAdapter implements SaldoProductoRepositoryPort {

    private final SpringDataSaldoProductoRepository repository;

    public SaldoProductoPersistenceAdapter(SpringDataSaldoProductoRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<SaldoProducto> findByProductoId(String productoId) {
        return repository.findById(productoId).map(SaldoProductoJpaEntity::toDomain);
    }

    @Override
    public List<SaldoProducto> findByProductoIdIn(Collection<String> productoIds) {
        return repository.findByProductoIdIn(productoIds).stream()
                .map(SaldoProductoJpaEntity::toDomain)
                .toList();
    }

    @Override
    public SaldoProducto save(SaldoProducto saldo) {
        SaldoProductoJpaEntity saved = repository.save(SaldoProductoJpaEntity.fromDomain(saldo));
        return saved.toDomain();
    }
}
