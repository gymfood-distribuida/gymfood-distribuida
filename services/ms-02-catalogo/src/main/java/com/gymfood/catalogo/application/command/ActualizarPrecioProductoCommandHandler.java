package com.gymfood.catalogo.application.command;

import com.gymfood.catalogo.application.dto.ProductoMapper;
import com.gymfood.catalogo.application.dto.ProductoResponse;
import com.gymfood.catalogo.domain.exception.ProductoNotFoundException;
import com.gymfood.catalogo.domain.model.CalculoMargen;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.port.out.PlantillaCachePort;
import com.gymfood.catalogo.domain.port.out.ProductoRepositoryPort;
import com.gymfood.catalogo.domain.service.MarginPolicyService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Command Handler CQRS para actualizar precios aplicando RF-03 y excepción de liquidación ADMIN.
 */
@Service
public class ActualizarPrecioProductoCommandHandler {

    private final ProductoRepositoryPort productoRepository;
    private final PlantillaCachePort plantillaCache;
    private final MarginPolicyService marginPolicyService;
    private final ProductoMapper productoMapper;

    public ActualizarPrecioProductoCommandHandler(
            ProductoRepositoryPort productoRepository,
            PlantillaCachePort plantillaCache,
            MarginPolicyService marginPolicyService,
            ProductoMapper productoMapper
    ) {
        this.productoRepository = productoRepository;
        this.plantillaCache = plantillaCache;
        this.marginPolicyService = marginPolicyService;
        this.productoMapper = productoMapper;
    }

    public ProductoResponse handle(ActualizarPrecioProductoCommand command) {
        Producto producto = productoRepository.findById(command.productoId())
                .orElseThrow(() -> new ProductoNotFoundException(command.productoId()));

        BigDecimal nuevoCosto = command.costoAdquisicion() != null
                ? command.costoAdquisicion()
                : producto.getCostoAdquisicion();

        marginPolicyService.validarRentabilidad(
                command.precioVenta(),
                nuevoCosto,
                command.motivo(),
                command.rolesUsuario()
        );

        CalculoMargen calculoMargen = marginPolicyService.calcularMargen(command.precioVenta(), nuevoCosto);
        producto.actualizarPrecio(command.precioVenta(), nuevoCosto, calculoMargen, Instant.now());

        Producto guardado = productoRepository.save(producto);
        plantillaCache.evictAll();
        return productoMapper.toResponse(guardado);
    }
}
