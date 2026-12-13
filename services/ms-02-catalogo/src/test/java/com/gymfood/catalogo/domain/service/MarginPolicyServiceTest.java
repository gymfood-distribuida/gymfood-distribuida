package com.gymfood.catalogo.domain.service;

import com.gymfood.catalogo.domain.exception.DescuentoNoAutorizadoException;
import com.gymfood.catalogo.domain.exception.LiquidacionNoAutorizadaException;
import com.gymfood.catalogo.domain.exception.MargenNegativoException;
import com.gymfood.catalogo.domain.model.CalculoMargen;
import com.gymfood.catalogo.domain.model.CategoriaProducto;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.model.ResultadoValidacionPrecio;
import com.gymfood.catalogo.domain.model.RolUsuario;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MarginPolicyServiceTest {

    private final MarginPolicyService service = new MarginPolicyService();

    @Test
    void deberiaCalcularMargenBrutoYPorcentajeCorrectamente() {
        CalculoMargen calculo = service.calcularMargen(
                new BigDecimal("120.00"),
                new BigDecimal("90.00")
        );

        assertThat(calculo.margenBruto()).isEqualByComparingTo("30.00");
        assertThat(calculo.margenPorcentaje()).isEqualByComparingTo("25.00");
    }

    @Test
    void deberiaRechazarMargenNegativoSinMotivoDeLiquidacion() {
        assertThatThrownBy(() -> service.validarRentabilidad(
                new BigDecimal("45.00"),
                new BigDecimal("60.00"),
                null,
                Set.of(RolUsuario.ADMIN)
        ))
                .isInstanceOf(MargenNegativoException.class)
                .satisfies(ex -> {
                    MargenNegativoException mn = (MargenNegativoException) ex;
                    assertThat(mn.getCostoAdquisicion()).isEqualByComparingTo("60.00");
                    assertThat(mn.getPrecioPropuesto()).isEqualByComparingTo("45.00");
                    assertThat(mn.getPerdidaProyectada()).isEqualByComparingTo("15.00");
                });
    }

    @Test
    void deberiaAprobarMargenNegativoCuandoRolEsAdminYMotivoEsLiquidacion() {
        service.validarRentabilidad(
                new BigDecimal("40.00"),
                new BigDecimal("60.00"),
                "LIQUIDACION_MERCADERIA",
                Set.of(RolUsuario.ADMIN)
        );
    }

    @Test
    void deberiaRechazarLiquidacionBajoCostoParaJefeOEmpleado() {
        assertThatThrownBy(() -> service.validarRentabilidad(
                new BigDecimal("40.00"),
                new BigDecimal("60.00"),
                "LIQUIDACION_MERCADERIA",
                Set.of(RolUsuario.JEFE)
        )).isInstanceOf(LiquidacionNoAutorizadaException.class);
    }

    @Test
    void deberiaBloquearDescuentoMayorAl5PorCientoParaEmpleadoSegunRN03() {
        Producto producto = crearProductoEjemplo("100.00", "70.00");

        assertThatThrownBy(() -> service.validarDescuentoCajero(
                producto,
                new BigDecimal("5.50"),
                Set.of(RolUsuario.EMPLEADO)
        ))
                .isInstanceOf(DescuentoNoAutorizadoException.class)
                .hasMessageContaining("RN-03");
    }

    @Test
    void deberiaPermitirDescuentoHasta5PorCientoParaEmpleadoYMayorParaAdmin() {
        Producto producto = crearProductoEjemplo("100.00", "70.00");

        ResultadoValidacionPrecio resultadoEmpleado = service.validarDescuentoCajero(
                producto,
                new BigDecimal("5.00"),
                Set.of(RolUsuario.EMPLEADO)
        );
        assertThat(resultadoEmpleado.precioFinal()).isEqualByComparingTo("95.00");
        assertThat(resultadoEmpleado.margenBrutoFinal()).isEqualByComparingTo("25.00");
        assertThat(resultadoEmpleado.aprobado()).isTrue();

        ResultadoValidacionPrecio resultadoAdmin = service.validarDescuentoCajero(
                producto,
                new BigDecimal("15.00"),
                Set.of(RolUsuario.ADMIN)
        );
        assertThat(resultadoAdmin.precioFinal()).isEqualByComparingTo("85.00");
        assertThat(resultadoAdmin.margenBrutoFinal()).isEqualByComparingTo("15.00");
    }

    private Producto crearProductoEjemplo(String precio, String costo) {
        BigDecimal p = new BigDecimal(precio);
        BigDecimal c = new BigDecimal(costo);
        return Producto.crearNuevo(
                "Creatina Monohidratada 300g",
                "Creatina pura micronizada",
                CategoriaProducto.CREATINAS,
                Map.of("porcion", "5g"),
                p,
                c,
                service.calcularMargen(p, c),
                null,
                Instant.now()
        );
    }
}
