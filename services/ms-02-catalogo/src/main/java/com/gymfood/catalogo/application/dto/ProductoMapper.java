package com.gymfood.catalogo.application.dto;

import com.gymfood.catalogo.domain.model.PlantillaProductoSnapshot;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.model.ResultadoValidacionPrecio;
import com.gymfood.catalogo.domain.port.out.MediaStoragePort;
import org.springframework.stereotype.Component;

/**
 * Mapper de entidades/objetos de dominio hacia DTOs de respuesta resolviendo la URL de S3.
 */
@Component
public class ProductoMapper {

    private final MediaStoragePort mediaStoragePort;

    public ProductoMapper(MediaStoragePort mediaStoragePort) {
        this.mediaStoragePort = mediaStoragePort;
    }

    public ProductoResponse toResponse(Producto producto) {
        String imagenUrl = mediaStoragePort.resolveImageUrl(producto.getImagenKey(), producto.getCategoria());
        return new ProductoResponse(
                producto.getProductoId(),
                producto.getNombre(),
                producto.getNombreNormalizado(),
                producto.getDescripcion(),
                producto.getCategoria(),
                producto.getTablaNutricional(),
                producto.getPrecioVenta(),
                producto.getCostoAdquisicion(),
                producto.getMargenBruto(),
                producto.getMargenPorcentaje(),
                producto.getEstado(),
                producto.getImagenKey(),
                imagenUrl,
                producto.getCreadoEn(),
                producto.getActualizadoEn()
        );
    }

    public PlantillaProductoResponse toPlantillaResponse(PlantillaProductoSnapshot snapshot) {
        String imagenUrl = mediaStoragePort.resolveImageUrl(snapshot.imagenKey(), snapshot.categoria());
        return new PlantillaProductoResponse(
                snapshot.productoId(),
                snapshot.nombre(),
                snapshot.descripcion(),
                snapshot.categoria(),
                snapshot.tablaNutricional(),
                snapshot.ultimoPrecio(),
                snapshot.costoAdquisicion(),
                snapshot.estado(),
                snapshot.imagenKey(),
                imagenUrl
        );
    }

    public ValidacionPrecioResponse toValidacionResponse(ResultadoValidacionPrecio resultado) {
        return new ValidacionPrecioResponse(
                resultado.productoId(),
                resultado.precioOriginal(),
                resultado.descuentoPorcentaje(),
                resultado.precioFinal(),
                resultado.margenBrutoFinal(),
                resultado.margenPorcentajeFinal(),
                resultado.margenPositivo(),
                resultado.aprobado()
        );
    }
}
