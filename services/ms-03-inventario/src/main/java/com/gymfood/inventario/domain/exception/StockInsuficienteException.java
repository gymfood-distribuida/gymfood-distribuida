package com.gymfood.inventario.domain.exception;

import com.gymfood.inventario.domain.model.CanalVenta;

/**
 * Se lanza cuando la cantidad solicitada supera la disponibilidad permitida para el canal (RN-01).
 */
public class StockInsuficienteException extends RuntimeException {

    private final String productoId;
    private final int stockFisico;
    private final int stockWeb;
    private final int cantidadSolicitada;
    private final CanalVenta canal;

    public StockInsuficienteException(
            String productoId,
            int stockFisico,
            int stockWeb,
            int cantidadSolicitada,
            CanalVenta canal
    ) {
        super(construirMensaje(productoId, stockFisico, stockWeb, cantidadSolicitada, canal));
        this.productoId = productoId;
        this.stockFisico = stockFisico;
        this.stockWeb = stockWeb;
        this.cantidadSolicitada = cantidadSolicitada;
        this.canal = canal;
    }

    private static String construirMensaje(
            String productoId,
            int stockFisico,
            int stockWeb,
            int cantidadSolicitada,
            CanalVenta canal
    ) {
        if (canal.aplicaBufferOmnicanal() && stockFisico > 0 && stockWeb < cantidadSolicitada) {
            return String.format(
                    "Stock insuficiente en canal %s para producto %s (solicitado: %d, disponible web: %d, stock fisico: %d). La ultima unidad fisica esta reservada para mostrador/POS; puede continuar por flujo de preventa.",
                    canal, productoId, cantidadSolicitada, stockWeb, stockFisico
            );
        }
        return String.format(
                "Stock insuficiente en canal %s para producto %s (solicitado: %d, disponible web: %d, stock fisico: %d).",
                canal, productoId, cantidadSolicitada, stockWeb, stockFisico
        );
    }

    public String getProductoId() {
        return productoId;
    }

    public int getStockFisico() {
        return stockFisico;
    }

    public int getStockWeb() {
        return stockWeb;
    }

    public int getCantidadSolicitada() {
        return cantidadSolicitada;
    }

    public CanalVenta getCanal() {
        return canal;
    }
}
