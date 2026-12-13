package com.gymfood.catalogo.domain.exception;

import java.math.BigDecimal;

/**
 * Excepción de dominio lanzada cuando un precio propuesto genera margen negativo
 * sin autorización de liquidación (RF-03).
 */
public class MargenNegativoException extends DomainException {

    private final BigDecimal costoAdquisicion;
    private final BigDecimal precioPropuesto;
    private final BigDecimal perdidaProyectada;

    public MargenNegativoException(
            BigDecimal costoAdquisicion,
            BigDecimal precioPropuesto,
            BigDecimal perdidaProyectada
    ) {
        super(
                "MARGEN_NEGATIVO",
                String.format(
                        "RF-03: El precio propuesto (%s) es menor al costo de adquisición (%s), generando una pérdida proyectada de %s.",
                        precioPropuesto, costoAdquisicion, perdidaProyectada
                )
        );
        this.costoAdquisicion = costoAdquisicion;
        this.precioPropuesto = precioPropuesto;
        this.perdidaProyectada = perdidaProyectada;
    }

    public BigDecimal getCostoAdquisicion() {
        return costoAdquisicion;
    }

    public BigDecimal getPrecioPropuesto() {
        return precioPropuesto;
    }

    public BigDecimal getPerdidaProyectada() {
        return perdidaProyectada;
    }
}
