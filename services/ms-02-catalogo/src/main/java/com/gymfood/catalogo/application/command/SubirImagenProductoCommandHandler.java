package com.gymfood.catalogo.application.command;

import com.gymfood.catalogo.application.dto.ProductoMapper;
import com.gymfood.catalogo.application.dto.ProductoResponse;
import com.gymfood.catalogo.domain.exception.ArchivoInvalidoException;
import com.gymfood.catalogo.domain.exception.ProductoNotFoundException;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.port.out.MediaStoragePort;
import com.gymfood.catalogo.domain.port.out.PlantillaCachePort;
import com.gymfood.catalogo.domain.port.out.ProductoRepositoryPort;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Command Handler CQRS para subir o reemplazar la imagen de un producto en S3.
 */
@Service
public class SubirImagenProductoCommandHandler {

    private final ProductoRepositoryPort productoRepository;
    private final MediaStoragePort mediaStorage;
    private final PlantillaCachePort plantillaCache;
    private final ProductoMapper productoMapper;

    public SubirImagenProductoCommandHandler(
            ProductoRepositoryPort productoRepository,
            MediaStoragePort mediaStorage,
            PlantillaCachePort plantillaCache,
            ProductoMapper productoMapper
    ) {
        this.productoRepository = productoRepository;
        this.mediaStorage = mediaStorage;
        this.plantillaCache = plantillaCache;
        this.productoMapper = productoMapper;
    }

    public ProductoResponse handle(SubirImagenProductoCommand command) {
        if (command.imagen() == null || command.imagen().bytes() == null || command.imagen().bytes().length == 0) {
            throw new ArchivoInvalidoException("Debe adjuntar un archivo de imagen válido.");
        }

        Producto producto = productoRepository.findById(command.productoId())
                .orElseThrow(() -> new ProductoNotFoundException(command.productoId()));

        String nuevaImagenKey = mediaStorage.uploadProductImage(
                producto.getProductoId(),
                command.imagen().originalFilename(),
                command.imagen().contentType(),
                command.imagen().bytes()
        );

        producto.actualizarImagenKey(nuevaImagenKey, Instant.now());
        Producto guardado = productoRepository.save(producto);
        plantillaCache.evictAll();
        return productoMapper.toResponse(guardado);
    }
}
