package com.gymfood.catalogo.application.command;

import com.gymfood.catalogo.application.dto.ProductoMapper;
import com.gymfood.catalogo.application.dto.ProductoResponse;
import com.gymfood.catalogo.domain.exception.ProductoDuplicadoException;
import com.gymfood.catalogo.domain.exception.ValidacionNegocioException;
import com.gymfood.catalogo.domain.model.CalculoMargen;
import com.gymfood.catalogo.domain.model.EstadoProducto;
import com.gymfood.catalogo.domain.model.Producto;
import com.gymfood.catalogo.domain.port.out.MediaStoragePort;
import com.gymfood.catalogo.domain.port.out.PlantillaCachePort;
import com.gymfood.catalogo.domain.port.out.ProductoRepositoryPort;
import com.gymfood.catalogo.domain.service.MarginPolicyService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

/**
 * Command Handler CQRS para registrar productos o reactivar fichas AGOTADO_HISTORICO.
 */
@Service
public class RegistrarProductoCommandHandler {

    private final ProductoRepositoryPort productoRepository;
    private final MediaStoragePort mediaStorage;
    private final PlantillaCachePort plantillaCache;
    private final MarginPolicyService marginPolicyService;
    private final ProductoMapper productoMapper;

    public RegistrarProductoCommandHandler(
            ProductoRepositoryPort productoRepository,
            MediaStoragePort mediaStorage,
            PlantillaCachePort plantillaCache,
            MarginPolicyService marginPolicyService,
            ProductoMapper productoMapper
    ) {
        this.productoRepository = productoRepository;
        this.mediaStorage = mediaStorage;
        this.plantillaCache = plantillaCache;
        this.marginPolicyService = marginPolicyService;
        this.productoMapper = productoMapper;
    }

    public ProductoResponse handle(RegistrarProductoCommand command) {
        if (command.nombre() == null || command.nombre().isBlank()) {
            throw new ValidacionNegocioException("El nombre del producto es obligatorio.");
        }
        if (command.categoria() == null) {
            throw new ValidacionNegocioException("La categoría del producto es obligatoria.");
        }

        marginPolicyService.validarRentabilidad(
                command.precioVenta(),
                command.costoAdquisicion(),
                command.motivo(),
                command.rolesUsuario()
        );
        CalculoMargen margen = marginPolicyService.calcularMargen(command.precioVenta(), command.costoAdquisicion());

        String nombreNormalizado = Producto.normalizarNombre(command.nombre());
        Optional<Producto> existenteOpt = productoRepository.findByNombreNormalizado(nombreNormalizado);
        Instant ahora = Instant.now();

        Producto producto;
        if (existenteOpt.isPresent()) {
            Producto existente = existenteOpt.get();
            if (existente.getEstado() == EstadoProducto.ACTIVO) {
                throw new ProductoDuplicadoException(command.nombre());
            }

            String nuevaImagenKey = subirImagenSiPresente(existente.getProductoId(), command.imagen());
            existente.reactivarYActualizar(
                    command.nombre(),
                    command.descripcion(),
                    command.categoria(),
                    command.tablaNutricional(),
                    command.precioVenta(),
                    command.costoAdquisicion(),
                    margen,
                    nuevaImagenKey,
                    ahora
            );
            producto = existente;
        } else {
            producto = Producto.crearNuevo(
                    command.nombre(),
                    command.descripcion(),
                    command.categoria(),
                    command.tablaNutricional(),
                    command.precioVenta(),
                    command.costoAdquisicion(),
                    margen,
                    null,
                    ahora
            );
            String imagenKey = subirImagenSiPresente(producto.getProductoId(), command.imagen());
            if (imagenKey != null) {
                producto.actualizarImagenKey(imagenKey, ahora);
            }
        }

        Producto guardado = productoRepository.save(producto);
        plantillaCache.evictAll();
        return productoMapper.toResponse(guardado);
    }

    private String subirImagenSiPresente(java.util.UUID productoId, ImagenArchivoCommandData imagen) {
        if (imagen == null || imagen.bytes() == null || imagen.bytes().length == 0) {
            return null;
        }
        return mediaStorage.uploadProductImage(
                productoId,
                imagen.originalFilename(),
                imagen.contentType(),
                imagen.bytes()
        );
    }
}
