package com.gymfood.catalogo.domain.port.out;

import com.gymfood.catalogo.domain.model.CategoriaProducto;

import java.util.UUID;

/**
 * Puerto de salida para almacenamiento y resolución de URLs multimedia en S3.
 */
public interface MediaStoragePort {

    /**
     * Sube la imagen del producto y retorna la clave relativa (imagenKey) en S3.
     */
    String uploadProductImage(UUID productoId, String originalFilename, String contentType, byte[] content);

    /**
     * Resuelve la URL pública de S3 para el producto, usando la imagen por defecto de la categoría
     * cuando imagenKey es nulo o vacío.
     */
    String resolveImageUrl(String imagenKey, CategoriaProducto categoria);
}
