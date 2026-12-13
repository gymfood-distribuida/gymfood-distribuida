package com.gymfood.catalogo.domain.service;

import com.gymfood.catalogo.domain.exception.DescuentoNoAutorizadoException;
import com.gymfood.catalogo.domain.exception.LiquidacionNoAutorizadaException;
import com.gymfood.catalogo.domain.exception.MargenNegativoException;
import com.gymfood.catalogo.domain.exception.ValidacionNegocioException;
import com.gymfood.catalogo.domain.model.CalculoMargen;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.model.ResultadoValidacionPrecio;
import com.gymfood.catalogo.domain.model.RolUsuario;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;

/**
 * Servicio de dominio encargado de las políticas de rentabilidad (RF-03)
 * y límites de descuento operativo en caja (RN-03).
 */
public class MarginPolicyService {

    public static final String MOTIVO_LIQUIDACION = "LIQUIDACION_MERCADERIA";
    public static final BigDecimal MAX_DESCUENTO_OPERATIVO = new BigDecimal("5.00");
    private static final BigDecimal CIEN = new BigDecimal("100");

    /**
     * Calcula el margen bruto y el porcentaje de margen sobre el precio de venta.
     */
    public CalculoMargen calcularMargen(BigDecimal precioVenta, BigDecimal costoAdquisicion) {
        validarMontosNoNegativos(precioVenta, costoAdquisicion);

        BigDecimal precio = precioVenta.setScale(2, RoundingMode.HALF_UP);
        BigDecimal costo = costoAdquisicion.setScale(2, RoundingMode.HALF_UP);
        BigDecimal margenBruto = precio.subtract(costo).setScale(2, RoundingMode.HALF_UP);

        BigDecimal margenPorcentaje;
        if (precio.compareTo(BigDecimal.ZERO) > 0) {
            margenPorcentaje = margenBruto
                    .multiply(CIEN)
                    .divide(precio, 2, RoundingMode.HALF_UP);
        } else if (costo.compareTo(BigDecimal.ZERO) > 0) {
            margenPorcentaje = new BigDecimal("-100.00");
        } else {
            margenPorcentaje = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        return new CalculoMargen(margenBruto, margenPorcentaje);
    }

    /**
     * Valida la regla RF-03: bloquea precios por debajo del costo salvo liquidación autorizada por ADMIN.
     */
    public void validarRentabilidad(
            BigDecimal precioPropuesto,
            BigDecimal costoAdquisicion,
            String motivo,
            Set<RolUsuario> roles
    ) {
        validarMontosNoNegativos(precioPropuesto, costoAdquisicion);

        BigDecimal precio = precioPropuesto.setScale(2, RoundingMode.HALF_UP);
        BigDecimal costo = costoAdquisicion.setScale(2, RoundingMode.HALF_UP);

        if (precio.compareTo(costo) < 0) {
            boolean esLiquidacion = motivo != null && MOTIVO_LIQUIDACION.equalsIgnoreCase(motivo.trim());
            if (!esLiquidacion) {
                BigDecimal perdidaProyectada = costo.subtract(precio).setScale(2, RoundingMode.HALF_UP);
                throw new MargenNegativoException(costo, precio, perdidaProyectada);
            }

            if (roles == null || !roles.contains(RolUsuario.ADMIN)) {
                throw new LiquidacionNoAutorizadaException(
                        "Solo un usuario con rol ADMIN puede autorizar precios bajo costo con motivo LIQUIDACION_MERCADERIA."
                );
            }
        }
    }

    /**
     * Valida la regla RN-03: un EMPLEADO o CAJERO no puede aplicar descuentos superiores al 5%.
     */
    public ResultadoValidacionPrecio validarDescuentoCajero(
            Producto producto,
            BigDecimal descuentoPorcentaje,
            Set<RolUsuario> roles
    ) {
        if (producto == null) {
            throw new ValidacionNegocioException("El producto es obligatorio para validar el descuento.");
        }
        if (descuentoPorcentaje == null
                || descuentoPorcentaje.compareTo(BigDecimal.ZERO) < 0
                || descuentoPorcentaje.compareTo(CIEN) > 0) {
            throw new ValidacionNegocioException("El descuentoPorcentaje debe estar entre 0 y 100.");
        }

        BigDecimal descuento = descuentoPorcentaje.setScale(2, RoundingMode.HALF_UP);
        boolean tienePrivilegioSuperior = roles != null
                && (roles.contains(RolUsuario.ADMIN) || roles.contains(RolUsuario.JEFE));

        if (!tienePrivilegioSuperior && descuento.compareTo(MAX_DESCUENTO_OPERATIVO) > 0) {
            throw new DescuentoNoAutorizadoException(
                    "Regla RN-03: el personal operativo (EMPLEADO/CAJERO) puede aplicar como máximo 5% de descuento. Solicitado: "
                            + descuento + "%."
            );
        }

        BigDecimal factor = BigDecimal.ONE.subtract(
                descuento.divide(CIEN, 6, RoundingMode.HALF_UP)
        );
        BigDecimal precioFinal = producto.getPrecioVenta()
                .multiply(factor)
                .setScale(2, RoundingMode.HALF_UP);

        CalculoMargen margenFinal = calcularMargen(precioFinal, producto.getCostoAdquisicion());
        boolean margenPositivo = margenFinal.margenBruto().compareTo(BigDecimal.ZERO) >= 0;

        return new ResultadoValidacionPrecio(
                producto.getProductoId(),
                producto.getPrecioVenta(),
                descuento,
                precioFinal,
                margenFinal.margenBruto(),
                margenFinal.margenPorcentaje(),
                margenPositivo,
                true
        );
    }

    private void validarMontosNoNegativos(BigDecimal precioVenta, BigDecimal costoAdquisicion) {
        if (precioVenta == null || costoAdquisicion == null) {
            throw new ValidacionNegocioException("precioVenta y costoAdquisicion son obligatorios.");
        }
        if (precioVenta.compareTo(BigDecimal.ZERO) < 0 || costoAdquisicion.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidacionNegocioException("precioVenta y costoAdquisicion no pueden ser negativos.");
        }
    }
}
