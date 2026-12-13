package com.gymfood.catalogo.application.query;

import com.gymfood.catalogo.application.dto.ProductoMapper;
import com.gymfood.catalogo.application.dto.ProductoResponse;
import com.gymfood.catalogo.domain.exception.ProductoNotFoundException;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.port.out.ProductoRepositoryPort;
import org.springframework.stereotype.Service;

/**
 * Query Handler CQRS para obtener el detalle de un producto.
 */
@Service
public class ObtenerProductoQueryHandler {

    private final ProductoRepositoryPort productoRepository;
    private final ProductoMapper productoMapper;

    public ObtenerProductoQueryHandler(
            ProductoRepositoryPort productoRepository,
            ProductoMapper productoMapper
    ) {
        this.productoRepository = productoRepository;
        this.productoMapper = productoMapper;
    }

    public ProductoResponse handle(ObtenerProductoQuery query) {
        Producto producto = productoRepository.findById(query.productoId())
                .orElseThrow(() -> new ProductoNotFoundException(query.productoId()));
        return productoMapper.toResponse(producto);
    }
}
