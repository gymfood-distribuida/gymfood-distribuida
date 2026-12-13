package com.gymfood.catalogo.application.command;

import java.util.UUID;

/**
 * Comando CQRS para subir o reemplazar la imagen de un producto en S3.
 */
public record SubirImagenProductoCommand(
        UUID productoId,
        ImagenArchivoCommandData imagen
) {
}
