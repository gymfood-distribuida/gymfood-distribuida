package com.gymfood.inventario.infrastructure.out.persistence.adapter;

import com.gymfood.inventario.domain.model.LoteInventario;
import com.gymfood.inventario.domain.port.out.LoteInventarioRepositoryPort;
import com.gymfood.inventario.infrastructure.out.persistence.entity.LoteInventarioJpaEntity;
import com.gymfood.inventario.infrastructure.out.persistence.repository.SpringDataLoteInventarioRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class LoteInventarioPersistenceAdapter implements LoteInventarioRepositoryPort {

    private final SpringDataLoteInventarioRepository repository;

    public LoteInventarioPersistenceAdapter(SpringDataLoteInventarioRepository repository) {
        this.repository = repository;
    }

    @Override
    public LoteInventario save(LoteInventario lote) {
        LoteInventarioJpaEntity saved = repository.save(LoteInventarioJpaEntity.fromDomain(lote));
        return saved.toDomain();
    }

    @Override
    public List<LoteInventario> saveAll(List<LoteInventario> lotes) {
        List<LoteInventarioJpaEntity> entities = lotes.stream()
                .map(LoteInventarioJpaEntity::fromDomain)
                .toList();
        return repository.saveAll(entities).stream()
                .map(LoteInventarioJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<LoteInventario> findByProductoIdOrderByFechaVencimientoAsc(String productoId) {
        return repository.findByProductoIdOrderByFechaVencimientoAsc(productoId).stream()
                .map(LoteInventarioJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<LoteInventario> findLotesConsumiblesFefo(String productoId) {
        return repository.findConsumiblesFefo(productoId).stream()
                .map(LoteInventarioJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<LoteInventario> findLotesProximosAVencer(LocalDate fechaLimite) {
        return repository.findProximosAVencer(fechaLimite).stream()
                .map(LoteInventarioJpaEntity::toDomain)
                .toList();
    }

    @Override
    public boolean existsProximoAVencerByProductoId(String productoId, LocalDate fechaLimite) {
        return repository.existsProximoAVencer(productoId, fechaLimite);
    }
}
