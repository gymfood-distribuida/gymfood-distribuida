package com.gymfood.catalogo.application.command;

/**
 * Contenido binario y metadatos de una imagen recibida por multipart.
 */
public record ImagenArchivoCommandData(
        String originalFilename,
        String contentType,
        byte[] bytes
) {
}
