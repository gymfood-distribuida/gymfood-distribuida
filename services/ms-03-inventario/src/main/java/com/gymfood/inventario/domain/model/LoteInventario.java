package com.gymfood.inventario.domain.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

/**
 * Lote de inventario con trazabilidad de fecha de vencimiento para consumo FEFO (RN-02)
 * y escaneo preventivo de caducidad (RF-04).
 */
public class LoteInventario {

    private final UUID loteId;
    private final String productoId;
    private final String nombreProducto;
    private final String numeroLote;
    private final int cantidadInicial;
    private int cantidadDisponible;
    private final LocalDate fechaVencimiento;
    private final Instant fechaIngreso;
    private EstadoLote estado;

    public LoteInventario(
            UUID loteId,
            String productoId,
            String nombreProducto,
            String numeroLote,
            int cantidadInicial,
            int cantidadDisponible,
            LocalDate fechaVencimiento,
            Instant fechaIngreso,
            EstadoLote estado
    ) {
        this.loteId = Objects.requireNonNull(loteId, "loteId es obligatorio");
        this.productoId = Objects.requireNonNull(productoId, "productoId es obligatorio");
        this.nombreProducto = Objects.requireNonNull(nombreProducto, "nombreProducto es obligatorio");
        this.numeroLote = Objects.requireNonNull(numeroLote, "numeroLote es obligatorio");
        if (cantidadInicial <= 0) {
            throw new IllegalArgumentException("cantidadInicial debe ser mayor a cero");
        }
        if (cantidadDisponible < 0 || cantidadDisponible > cantidadInicial) {
            throw new IllegalArgumentException("cantidadDisponible invalida");
        }
        this.cantidadInicial = cantidadInicial;
        this.cantidadDisponible = cantidadDisponible;
        this.fechaVencimiento = Objects.requireNonNull(fechaVencimiento, "fechaVencimiento es obligatorio");
        this.fechaIngreso = fechaIngreso != null ? fechaIngreso : Instant.now();
        this.estado = estado != null ? estado : EstadoLote.ACTIVO;
    }

    public static LoteInventario nuevoIngreso(
            String productoId,
            String nombreProducto,
            String numeroLote,
            int cantidad,
            LocalDate fechaVencimiento
    ) {
        return new LoteInventario(
                UUID.randomUUID(),
                productoId,
                nombreProducto,
                numeroLote,
                cantidad,
                cantidad,
                fechaVencimiento,
                Instant.now(),
                EstadoLote.ACTIVO
        );
    }

    public int consumir(int cantidadRequerida) {
        if (cantidadRequerida <= 0 || cantidadDisponible <= 0 || estado == EstadoLote.AGOTADO) {
            return 0;
        }
        int consumido = Math.min(cantidadDisponible, cantidadRequerida);
        this.cantidadDisponible -= consumido;
        if (this.cantidadDisponible == 0) {
            this.estado = EstadoLote.AGOTADO;
        }
        return consumido;
    }

    public boolean estaProximoAVencer(LocalDate hoy, int diasUmbral) {
        return cantidadDisponible > 0 && !fechaVencimiento.isAfter(hoy.plusDays(diasUmbral));
    }

    public boolean marcarProximoVencerSiAplica(LocalDate hoy, int diasUmbral) {
        if (estaProximoAVencer(hoy, diasUmbral)) {
            this.estado = EstadoLote.PROXIMO_VENCER;
            return true;
        }
        return false;
    }

    public long diasRestantes(LocalDate hoy) {
        return ChronoUnit.DAYS.between(hoy, fechaVencimiento);
    }

    public UUID getLoteId() {
        return loteId;
    }

    public String getProductoId() {
        return productoId;
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public String getNumeroLote() {
        return numeroLote;
    }

    public int getCantidadInicial() {
        return cantidadInicial;
    }

    public int getCantidadDisponible() {
        return cantidadDisponible;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public Instant getFechaIngreso() {
        return fechaIngreso;
    }

    public EstadoLote getEstado() {
        return estado;
    }
}
