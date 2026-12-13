package com.gymfood.inventario.infrastructure.out.persistence.repository;

import com.gymfood.inventario.infrastructure.out.persistence.entity.LoteInventarioJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface SpringDataLoteInventarioRepository extends JpaRepository<LoteInventarioJpaEntity, UUID> {

    List<LoteInventarioJpaEntity> findByProductoIdOrderByFechaVencimientoAsc(String productoId);

    @Query("""
            SELECT l FROM LoteInventarioJpaEntity l
            WHERE l.productoId = :productoId
              AND l.cantidadDisponible > 0
              AND l.estado <> com.gymfood.inventario.domain.model.EstadoLote.AGOTADO
            ORDER BY l.fechaVencimiento ASC, l.fechaIngreso ASC
            """)
    List<LoteInventarioJpaEntity> findConsumiblesFefo(@Param("productoId") String productoId);

    @Query("""
            SELECT l FROM LoteInventarioJpaEntity l
            WHERE l.cantidadDisponible > 0
              AND l.fechaVencimiento <= :fechaLimite
            ORDER BY l.fechaVencimiento ASC
            """)
    List<LoteInventarioJpaEntity> findProximosAVencer(@Param("fechaLimite") LocalDate fechaLimite);

    @Query("""
            SELECT COUNT(l) > 0 FROM LoteInventarioJpaEntity l
            WHERE l.productoId = :productoId
              AND l.cantidadDisponible > 0
              AND (l.estado = com.gymfood.inventario.domain.model.EstadoLote.PROXIMO_VENCER
                   OR l.fechaVencimiento <= :fechaLimite)
            """)
    boolean existsProximoAVencer(
            @Param("productoId") String productoId,
            @Param("fechaLimite") LocalDate fechaLimite
    );
}
