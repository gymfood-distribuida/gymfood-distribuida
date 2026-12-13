package com.gymfood.catalogo.application.query;

import com.gymfood.catalogo.application.dto.PaginaProductosResponse;
import com.gymfood.catalogo.application.dto.ProductoMapper;
import com.gymfood.catalogo.application.dto.ProductoResponse;
import com.gymfood.catalogo.domain.model.EstadoProducto;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.port.out.ProductoRepositoryPort;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Query Handler CQRS para listar productos del catálogo.
 */
@Service
public class ListarProductosQueryHandler {

    private final ProductoRepositoryPort productoRepository;
    private final ProductoMapper productoMapper;

    public ListarProductosQueryHandler(
            ProductoRepositoryPort productoRepository,
            ProductoMapper productoMapper
    ) {
        this.productoRepository = productoRepository;
        this.productoMapper = productoMapper;
    }

    public PaginaProductosResponse handle(ListarProductosQuery query) {
        int safePage = Math.max(query.page(), 0);
        int safeSize = Math.min(Math.max(query.size(), 1), 100);

        List<Producto> base = query.categoria() != null
                ? productoRepository.findByCategoria(query.categoria())
                : productoRepository.findAll();

        String terminoNormalizado = query.q() != null && !query.q().isBlank()
                ? Producto.normalizarNombre(query.q())
                : null;
        String terminoLower = query.q() != null && !query.q().isBlank()
                ? query.q().trim().toLowerCase(Locale.ROOT)
                : null;

        List<Producto> filtrados = base.stream()
                .filter(p -> query.incluirAgotados() || p.getEstado() == EstadoProducto.ACTIVO)
                .filter(p -> coincideBusqueda(p, terminoNormalizado, terminoLower))
                .sorted(Comparator.comparing(Producto::getNombre, String.CASE_INSENSITIVE_ORDER))
                .toList();

        long totalItems = filtrados.size();
        int totalPages = totalItems == 0 ? 0 : (int) Math.ceil((double) totalItems / safeSize);
        int fromIndex = Math.min(safePage * safeSize, filtrados.size());
        int toIndex = Math.min(fromIndex + safeSize, filtrados.size());

        List<ProductoResponse> items = filtrados.subList(fromIndex, toIndex).stream()
                .map(productoMapper::toResponse)
                .toList();

        return new PaginaProductosResponse(items, safePage, safeSize, totalItems, totalPages);
    }

    private boolean coincideBusqueda(Producto producto, String terminoNormalizado, String terminoLower) {
        if (terminoNormalizado == null) {
            return true;
        }
        if (producto.getNombreNormalizado().contains(terminoNormalizado)) {
            return true;
        }
        return producto.getDescripcion() != null
                && producto.getDescripcion().toLowerCase(Locale.ROOT).contains(terminoLower);
    }
}
