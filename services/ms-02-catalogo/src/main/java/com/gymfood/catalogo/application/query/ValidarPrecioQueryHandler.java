package com.gymfood.catalogo.application.query;

import com.gymfood.catalogo.application.dto.ProductoMapper;
import com.gymfood.catalogo.application.dto.ValidacionPrecioResponse;
import com.gymfood.catalogo.domain.exception.ProductoNotFoundException;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.model.ResultadoValidacionPrecio;
import com.gymfood.catalogo.domain.port.out.ProductoRepositoryPort;
import com.gymfood.catalogo.domain.service.MarginPolicyService;
import org.springframework.stereotype.Service;

/**
 * Query Handler CQRS para validar descuentos de caja según RN-03 y calcular precio/margen final.
 */
@Service
public class ValidarPrecioQueryHandler {

    private final ProductoRepositoryPort productoRepository;
    private final MarginPolicyService marginPolicyService;
    private final ProductoMapper productoMapper;

    public ValidarPrecioQueryHandler(
            ProductoRepositoryPort productoRepository,
            MarginPolicyService marginPolicyService,
            ProductoMapper productoMapper
    ) {
        this.productoRepository = productoRepository;
        this.marginPolicyService = marginPolicyService;
        this.productoMapper = productoMapper;
    }

    public ValidacionPrecioResponse handle(ValidarPrecioQuery query) {
        Producto producto = productoRepository.findById(query.productoId())
                .orElseThrow(() -> new ProductoNotFoundException(query.productoId()));

        ResultadoValidacionPrecio resultado = marginPolicyService.validarDescuentoCajero(
                producto,
                query.descuentoPorcentaje(),
                query.rolesUsuario()
        );
        return productoMapper.toValidacionResponse(resultado);
    }
}
