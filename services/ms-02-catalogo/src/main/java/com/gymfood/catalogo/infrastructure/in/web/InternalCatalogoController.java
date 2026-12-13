package com.gymfood.catalogo.infrastructure.in.web;

import com.gymfood.catalogo.application.command.CambiarEstadoProductoCommand;
import com.gymfood.catalogo.application.command.CambiarEstadoProductoCommandHandler;
import com.gymfood.catalogo.application.dto.ProductoResponse;
import com.gymfood.catalogo.infrastructure.in.web.dto.CambiarEstadoRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Controlador REST interno para comunicación servicio-a-servicio (ms-03-inventario).
 */
@RestController
@RequestMapping("/api/internal/catalogo")
public class InternalCatalogoController {

    private final CambiarEstadoProductoCommandHandler cambiarEstadoHandler;

    public InternalCatalogoController(CambiarEstadoProductoCommandHandler cambiarEstadoHandler) {
        this.cambiarEstadoHandler = cambiarEstadoHandler;
    }

    @PatchMapping("/productos/{id}/estado")
    public ResponseEntity<ProductoResponse> cambiarEstado(
            @PathVariable UUID id,
            @Valid @RequestBody CambiarEstadoRequest request
    ) {
        ProductoResponse response = cambiarEstadoHandler.handle(
                new CambiarEstadoProductoCommand(id, request.estado())
        );
        return ResponseEntity.ok(response);
    }
}
