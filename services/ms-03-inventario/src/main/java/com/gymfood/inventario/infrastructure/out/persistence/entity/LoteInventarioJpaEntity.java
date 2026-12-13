package com.gymfood.inventario.infrastructure.out.persistence.entity;

import com.gymfood.inventario.domain.model.EstadoLote;
import com.gymfood.inventario.domain.model.LoteInventario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "lotes_inventario",
        indexes = @Index(name = "idx_lotes_producto_id", columnList = "producto_id")
)
public class LoteInventarioJpaEntity {

    @Id
    @Column(name = "lote_id", nullable = false)
    private UUID loteId;

    @Column(name = "producto_id", nullable = false, length = 120)
    private String productoId;

    @Column(name = "nombre_producto", nullable = false, length = 255)
    private String nombreProducto;

    @Column(name = "numero_lote", nullable = false, length = 100)
    private String numeroLote;

    @Column(name = "cantidad_inicial", nullable = false)
    private Integer cantidadInicial;

    @Column(name = "cantidad_disponible", nullable = false)
    private Integer cantidadDisponible;

    @Column(name = "fecha_vencimiento", nullable = false)
    private LocalDate fechaVencimiento;

    @Column(name = "fecha_ingreso", nullable = false)
    private Instant fechaIngreso;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 30)
    private EstadoLote estado;

    protected LoteInventarioJpaEntity() {
    }

    public LoteInventarioJpaEntity(
            UUID loteId,
            String productoId,
            String nombreProducto,
            String numeroLote,
            Integer cantidadInicial,
            Integer cantidadDisponible,
            LocalDate fechaVencimiento,
            Instant fechaIngreso,
            EstadoLote estado
    ) {
        this.loteId = loteId;
        this.productoId = productoId;
        this.nombreProducto = nombreProducto;
        this.numeroLote = numeroLote;
        this.cantidadInicial = cantidadInicial;
        this.cantidadDisponible = cantidadDisponible;
        this.fechaVencimiento = fechaVencimiento;
        this.fechaIngreso = fechaIngreso;
        this.estado = estado;
    }

    public static LoteInventarioJpaEntity fromDomain(LoteInventario domain) {
        return new LoteInventarioJpaEntity(
                domain.getLoteId(),
                domain.getProductoId(),
                domain.getNombreProducto(),
                domain.getNumeroLote(),
                domain.getCantidadInicial(),
                domain.getCantidadDisponible(),
                domain.getFechaVencimiento(),
                domain.getFechaIngreso(),
                domain.getEstado()
        );
    }

    public LoteInventario toDomain() {
        return new LoteInventario(
                loteId,
                productoId,
                nombreProducto,
                numeroLote,
                cantidadInicial,
                cantidadDisponible,
                fechaVencimiento,
                fechaIngreso,
                estado
        );
    }
}
