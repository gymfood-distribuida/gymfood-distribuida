package com.gymfood.inventario.domain.model;

import com.gymfood.inventario.domain.exception.StockInsuficienteException;

import java.time.Instant;
import java.util.Objects;

/**
 * Agregado de saldo consolidado por producto.
 * Implementa la regla RN-01 (Buffer de Seguridad Omnicanal).
 */
public class SaldoProducto {

    private final String productoId;
    private String nombreProducto;
    private int stockFisicoTotal;
    private Long version;
    private Instant actualizadoEn;

    public SaldoProducto(
            String productoId,
            String nombreProducto,
            int stockFisicoTotal,
            Long version,
            Instant actualizadoEn
    ) {
        this.productoId = Objects.requireNonNull(productoId, "productoId es obligatorio");
        this.nombreProducto = Objects.requireNonNull(nombreProducto, "nombreProducto es obligatorio");
        if (stockFisicoTotal < 0) {
            throw new IllegalArgumentException("stockFisicoTotal no puede ser negativo");
        }
        this.stockFisicoTotal = stockFisicoTotal;
        this.version = version;
        this.actualizadoEn = actualizadoEn != null ? actualizadoEn : Instant.now();
    }

    public static SaldoProducto crearNuevo(String productoId, String nombreProducto) {
        return new SaldoProducto(productoId, nombreProducto, 0, null, Instant.now());
    }

    /**
     * RN-01: Reserva siempre 1 unidad fisica para mostrador/POS.
     */
    public int calcularStockWeb() {
        return Math.max(0, stockFisicoTotal - 1);
    }

    public int disponibleParaCanal(CanalVenta canal) {
        Objects.requireNonNull(canal, "canal es obligatorio");
        return canal.aplicaBufferOmnicanal() ? calcularStockWeb() : stockFisicoTotal;
    }

    public void validarDisponibilidad(int cantidad, CanalVenta canal) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad solicitada debe ser mayor a cero");
        }
        int disponible = disponibleParaCanal(canal);
        if (cantidad > disponible) {
            throw new StockInsuficienteException(
                    productoId,
                    stockFisicoTotal,
                    calcularStockWeb(),
                    cantidad,
                    canal
            );
        }
    }

    public void descontar(int cantidad, CanalVenta canal) {
        validarDisponibilidad(cantidad, canal);
        this.stockFisicoTotal -= cantidad;
        this.actualizadoEn = Instant.now();
    }

    public void sumarStock(int cantidad, String nuevoNombreProducto) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad de ingreso debe ser mayor a cero");
        }
        if (nuevoNombreProducto != null && !nuevoNombreProducto.isBlank()) {
            this.nombreProducto = nuevoNombreProducto;
        }
        this.stockFisicoTotal += cantidad;
        this.actualizadoEn = Instant.now();
    }

    public String getProductoId() {
        return productoId;
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public int getStockFisicoTotal() {
        return stockFisicoTotal;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getActualizadoEn() {
        return actualizadoEn;
    }
}
