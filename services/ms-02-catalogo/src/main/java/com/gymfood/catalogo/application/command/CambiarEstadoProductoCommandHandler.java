package com.gymfood.catalogo.application.command;

import com.gymfood.catalogo.application.dto.ProductoMapper;
import com.gymfood.catalogo.application.dto.ProductoResponse;
import com.gymfood.catalogo.domain.exception.ProductoNotFoundException;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.port.out.PlantillaCachePort;
import com.gymfood.catalogo.domain.port.out.ProductoRepositoryPort;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Command Handler CQRS para actualizar el estado operativo del producto (invocado por ms-03-inventario).
 */
@Service
public class CambiarEstadoProductoCommandHandler {

    private final ProductoRepositoryPort productoRepository;
    private final PlantillaCachePort plantillaCache;
    private final ProductoMapper productoMapper;

    public CambiarEstadoProductoCommandHandler(
            ProductoRepositoryPort productoRepository,
            PlantillaCachePort plantillaCache,
            ProductoMapper productoMapper
    ) {
        this.productoRepository = productoRepository;
        this.plantillaCache = plantillaCache;
        this.productoMapper = productoMapper;
    }

    public ProductoResponse handle(CambiarEstadoProductoCommand command) {
        Producto producto = productoRepository.findById(command.productoId())
                .orElseThrow(() -> new ProductoNotFoundException(command.productoId()));

        producto.cambiarEstado(command.estado(), Instant.now());
        Producto guardado = productoRepository.save(producto);
        plantillaCache.evictAll();
        return productoMapper.toResponse(guardado);
    }
}
