package com.gymfood.inventario.infrastructure.out.persistence.repository;

import com.gymfood.inventario.infrastructure.out.persistence.entity.SaldoProductoJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface SpringDataSaldoProductoRepository extends JpaRepository<SaldoProductoJpaEntity, String> {

    List<SaldoProductoJpaEntity> findByProductoIdIn(Collection<String> productoIds);
}
