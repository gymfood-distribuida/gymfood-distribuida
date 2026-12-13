package com.gymfood.inventario.infrastructure.out.persistence.entity;

import com.gymfood.inventario.domain.model.SaldoProducto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "saldos_producto")
public class SaldoProductoJpaEntity {

    @Id
    @Column(name = "producto_id", nullable = false, length = 120)
    private String productoId;

    @Column(name = "nombre_producto", nullable = false, length = 255)
    private String nombreProducto;

    @Column(name = "stock_fisico_total", nullable = false)
    private Integer stockFisicoTotal;

    @Version
    @Column(name = "version")
    private Long version;

    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    protected SaldoProductoJpaEntity() {
    }

    public SaldoProductoJpaEntity(
            String productoId,
            String nombreProducto,
            Integer stockFisicoTotal,
            Long version,
            Instant actualizadoEn
    ) {
        this.productoId = productoId;
        this.nombreProducto = nombreProducto;
        this.stockFisicoTotal = stockFisicoTotal;
        this.version = version;
        this.actualizadoEn = actualizadoEn;
    }

    public static SaldoProductoJpaEntity fromDomain(SaldoProducto domain) {
        return new SaldoProductoJpaEntity(
                domain.getProductoId(),
                domain.getNombreProducto(),
                domain.getStockFisicoTotal(),
                domain.getVersion(),
                domain.getActualizadoEn()
        );
    }

    public SaldoProducto toDomain() {
        return new SaldoProducto(
                productoId,
                nombreProducto,
                stockFisicoTotal,
                version,
                actualizadoEn
        );
    }
}
