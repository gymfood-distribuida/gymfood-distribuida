package com.gymfood.catalogo.infrastructure.in.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymfood.catalogo.application.command.ActualizarPrecioProductoCommand;
import com.gymfood.catalogo.application.command.ActualizarPrecioProductoCommandHandler;
import com.gymfood.catalogo.application.command.ImagenArchivoCommandData;
import com.gymfood.catalogo.application.command.RegistrarProductoCommand;
import com.gymfood.catalogo.application.command.RegistrarProductoCommandHandler;
import com.gymfood.catalogo.application.command.SubirImagenProductoCommand;
import com.gymfood.catalogo.application.command.SubirImagenProductoCommandHandler;
import com.gymfood.catalogo.application.dto.PaginaProductosResponse;
import com.gymfood.catalogo.application.dto.PlantillaProductoResponse;
import com.gymfood.catalogo.application.dto.ProductoResponse;
import com.gymfood.catalogo.application.dto.ValidacionPrecioResponse;
import com.gymfood.catalogo.application.query.BuscarPlantillasQuery;
import com.gymfood.catalogo.application.query.BuscarPlantillasQueryHandler;
import com.gymfood.catalogo.application.query.ListarProductosQuery;
import com.gymfood.catalogo.application.query.ListarProductosQueryHandler;
import com.gymfood.catalogo.application.query.ObtenerProductoQuery;
import com.gymfood.catalogo.application.query.ObtenerProductoQueryHandler;
import com.gymfood.catalogo.application.query.ValidarPrecioQuery;
import com.gymfood.catalogo.application.query.ValidarPrecioQueryHandler;
import com.gymfood.catalogo.domain.exception.ArchivoInvalidoException;
import com.gymfood.catalogo.domain.exception.ValidacionNegocioException;
import com.gymfood.catalogo.domain.model.CategoriaProducto;
import com.gymfood.catalogo.infrastructure.in.web.dto.ActualizarPrecioRequest;
import com.gymfood.catalogo.infrastructure.in.web.dto.RegistrarProductoRequest;
import com.gymfood.catalogo.infrastructure.in.web.dto.ValidarPrecioRequest;
import com.gymfood.catalogo.infrastructure.security.SecurityContextRoleExtractor;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Controlador REST público y administrativo del catálogo GymFood (CQRS).
 */
@RestController
@RequestMapping("/api/v1/catalogo")
public class CatalogoController {

    private static final TypeReference<Map<String, Object>> MAP_TYPE_REF = new TypeReference<>() {
    };

    private final ListarProductosQueryHandler listarProductosHandler;
    private final ObtenerProductoQueryHandler obtenerProductoHandler;
    private final BuscarPlantillasQueryHandler buscarPlantillasHandler;
    private final ValidarPrecioQueryHandler validarPrecioHandler;
    private final RegistrarProductoCommandHandler registrarProductoHandler;
    private final SubirImagenProductoCommandHandler subirImagenHandler;
    private final ActualizarPrecioProductoCommandHandler actualizarPrecioHandler;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public CatalogoController(
            ListarProductosQueryHandler listarProductosHandler,
            ObtenerProductoQueryHandler obtenerProductoHandler,
            BuscarPlantillasQueryHandler buscarPlantillasHandler,
            ValidarPrecioQueryHandler validarPrecioHandler,
            RegistrarProductoCommandHandler registrarProductoHandler,
            SubirImagenProductoCommandHandler subirImagenHandler,
            ActualizarPrecioProductoCommandHandler actualizarPrecioHandler,
            ObjectMapper objectMapper,
            Validator validator
    ) {
        this.listarProductosHandler = listarProductosHandler;
        this.obtenerProductoHandler = obtenerProductoHandler;
        this.buscarPlantillasHandler = buscarPlantillasHandler;
        this.validarPrecioHandler = validarPrecioHandler;
        this.registrarProductoHandler = registrarProductoHandler;
        this.subirImagenHandler = subirImagenHandler;
        this.actualizarPrecioHandler = actualizarPrecioHandler;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @GetMapping("/productos")
    public ResponseEntity<PaginaProductosResponse> listarProductos(
            @RequestParam(required = false) CategoriaProducto categoria,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean incluirAgotados,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PaginaProductosResponse response = listarProductosHandler.handle(
                new ListarProductosQuery(categoria, q, incluirAgotados, page, size)
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/productos/{id}")
    public ResponseEntity<ProductoResponse> obtenerProducto(@PathVariable UUID id) {
        return ResponseEntity.ok(obtenerProductoHandler.handle(new ObtenerProductoQuery(id)));
    }

    @GetMapping("/plantillas")
    public ResponseEntity<List<PlantillaProductoResponse>> buscarPlantillas(
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(buscarPlantillasHandler.handle(new BuscarPlantillasQuery(q)));
    }

    @PostMapping(value = "/productos", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ProductoResponse> registrarProductoJson(
            @Valid @RequestBody RegistrarProductoRequest request
    ) {
        ProductoResponse response = ejecutarRegistro(request, null);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping(value = "/productos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductoResponse> registrarProductoMultipart(
            @RequestPart(value = "producto", required = false) String productoJson,
            @RequestParam(value = "nombre", required = false) String nombre,
            @RequestParam(value = "descripcion", required = false) String descripcion,
            @RequestParam(value = "categoria", required = false) CategoriaProducto categoria,
            @RequestParam(value = "tablaNutricional", required = false) String tablaNutricionalJson,
            @RequestParam(value = "precioVenta", required = false) BigDecimal precioVenta,
            @RequestParam(value = "costoAdquisicion", required = false) BigDecimal costoAdquisicion,
            @RequestParam(value = "motivo", required = false) String motivo,
            @RequestPart(value = "imagen", required = false) MultipartFile imagen
    ) {
        RegistrarProductoRequest request = parseMultipartRequest(
                productoJson, nombre, descripcion, categoria,
                tablaNutricionalJson, precioVenta, costoAdquisicion, motivo
        );
        validarRequest(request);

        ImagenArchivoCommandData imagenData = toImagenCommandData(imagen);
        ProductoResponse response = ejecutarRegistro(request, imagenData);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping(value = "/productos/{id}/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductoResponse> subirImagen(
            @PathVariable UUID id,
            @RequestPart("imagen") MultipartFile imagen
    ) {
        ImagenArchivoCommandData imagenData = toImagenCommandData(imagen);
        ProductoResponse response = subirImagenHandler.handle(new SubirImagenProductoCommand(id, imagenData));
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/productos/{id}/precio")
    public ResponseEntity<ProductoResponse> actualizarPrecio(
            @PathVariable UUID id,
            @Valid @RequestBody ActualizarPrecioRequest request
    ) {
        ProductoResponse response = actualizarPrecioHandler.handle(
                new ActualizarPrecioProductoCommand(
                        id,
                        request.precioVenta(),
                        request.costoAdquisicion(),
                        request.motivo(),
                        SecurityContextRoleExtractor.extractCurrentRoles()
                )
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/validar-precio")
    public ResponseEntity<ValidacionPrecioResponse> validarPrecio(
            @Valid @RequestBody ValidarPrecioRequest request
    ) {
        ValidacionPrecioResponse response = validarPrecioHandler.handle(
                new ValidarPrecioQuery(
                        request.productoId(),
                        request.descuentoPorcentaje(),
                        SecurityContextRoleExtractor.extractCurrentRoles()
                )
        );
        return ResponseEntity.ok(response);
    }

    private ProductoResponse ejecutarRegistro(RegistrarProductoRequest request, ImagenArchivoCommandData imagenData) {
        return registrarProductoHandler.handle(
                new RegistrarProductoCommand(
                        request.nombre(),
                        request.descripcion(),
                        request.categoria(),
                        request.tablaNutricional(),
                        request.precioVenta(),
                        request.costoAdquisicion(),
                        request.motivo(),
                        imagenData,
                        SecurityContextRoleExtractor.extractCurrentRoles()
                )
        );
    }

    private RegistrarProductoRequest parseMultipartRequest(
            String productoJson,
            String nombre,
            String descripcion,
            CategoriaProducto categoria,
            String tablaNutricionalJson,
            BigDecimal precioVenta,
            BigDecimal costoAdquisicion,
            String motivo
    ) {
        if (productoJson != null && !productoJson.isBlank()) {
            try {
                return objectMapper.readValue(productoJson, RegistrarProductoRequest.class);
            } catch (JsonProcessingException ex) {
                throw new ValidacionNegocioException("JSON inválido en la parte 'producto': " + ex.getOriginalMessage());
            }
        }

        Map<String, Object> tablaNutricional = Collections.emptyMap();
        if (tablaNutricionalJson != null && !tablaNutricionalJson.isBlank()) {
            try {
                tablaNutricional = objectMapper.readValue(tablaNutricionalJson, MAP_TYPE_REF);
            } catch (JsonProcessingException ex) {
                throw new ValidacionNegocioException("JSON inválido en 'tablaNutricional': " + ex.getOriginalMessage());
            }
        }

        return new RegistrarProductoRequest(
                nombre,
                descripcion,
                categoria,
                tablaNutricional,
                precioVenta,
                costoAdquisicion,
                motivo
        );
    }

    private void validarRequest(RegistrarProductoRequest request) {
        Set<ConstraintViolation<RegistrarProductoRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }

    private ImagenArchivoCommandData toImagenCommandData(MultipartFile imagen) {
        if (imagen == null || imagen.isEmpty()) {
            return null;
        }
        try {
            return new ImagenArchivoCommandData(
                    imagen.getOriginalFilename(),
                    imagen.getContentType(),
                    imagen.getBytes()
            );
        } catch (IOException ex) {
            throw new ArchivoInvalidoException("No se pudo leer el contenido del archivo de imagen.");
        }
    }
}
