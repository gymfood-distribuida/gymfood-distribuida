package com.gymfood.catalogo.infrastructure.out.cache.redis;

import com.gymfood.catalogo.domain.model.PlantillaProductoSnapshot;
import com.gymfood.catalogo.domain.model.Producto;

import java.util.List;

/**
 * Utilidad compartida para convertir productos de dominio en snapshots de plantilla.
 */
final class PlantillaSnapshotConverter {

    private PlantillaSnapshotConverter() {
    }

    static List<PlantillaProductoSnapshot> fromProductos(List<Producto> productos) {
        return productos.stream()
                .map(p -> new PlantillaProductoSnapshot(
                        p.getProductoId(),
                        p.getNombre(),
                        p.getNombreNormalizado(),
                        p.getDescripcion(),
                        p.getCategoria(),
                        p.getTablaNutricional(),
                        p.getPrecioVenta(),
                        p.getCostoAdquisicion(),
                        p.getEstado(),
                        p.getImagenKey()
                ))
                .toList();
    }
}
