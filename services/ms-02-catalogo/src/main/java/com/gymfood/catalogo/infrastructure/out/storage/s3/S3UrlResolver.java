package com.gymfood.catalogo.infrastructure.out.storage.s3;

import com.gymfood.catalogo.domain.exception.ArchivoInvalidoException;
import com.gymfood.catalogo.domain.model.CategoriaProducto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Componente compartido para validar archivos, generar claves S3 y resolver URLs por defecto.
 */
@Component
public class S3UrlResolver {

    public static final int MAX_FILE_SIZE_BYTES = 5 * 1024 * 1024;

    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final String bucketName;

    public S3UrlResolver(@Value("${catalogo.media.bucket}") String bucketName) {
        this.bucketName = bucketName;
    }

    public String validateAndBuildKey(UUID productoId, String contentType, byte[] content) {
        if (content == null || content.length == 0) {
            throw new ArchivoInvalidoException("El archivo de imagen no puede estar vacío.");
        }
        if (content.length > MAX_FILE_SIZE_BYTES) {
            throw new ArchivoInvalidoException("La imagen excede el tamaño máximo permitido de 5 MB.");
        }

        String normalizedType = contentType == null ? "" : contentType.trim().toLowerCase(Locale.ROOT);
        String extension = ALLOWED_CONTENT_TYPES.get(normalizedType);
        if (extension == null) {
            throw new ArchivoInvalidoException(
                    "Formato de imagen no soportado. Permitidos: image/jpeg, image/png, image/webp."
            );
        }

        return String.format("productos/%s/%s.%s", productoId, UUID.randomUUID(), extension);
    }

    public String resolveImageUrl(String imagenKey, CategoriaProducto categoria) {
        String baseUrl = String.format("https://%s.s3.amazonaws.com/", bucketName);
        if (imagenKey != null && !imagenKey.isBlank()) {
            String cleanKey = imagenKey.startsWith("/") ? imagenKey.substring(1) : imagenKey;
            return baseUrl + cleanKey;
        }
        return baseUrl + defaultKeyForCategory(categoria);
    }

    private String defaultKeyForCategory(CategoriaProducto categoria) {
        if (categoria == null) {
            return "defaults/suplemento-default.png";
        }
        return switch (categoria) {
            case PROTEINAS -> "defaults/proteina.png";
            case CREATINAS -> "defaults/creatina.png";
            case PRE_ENTRENOS -> "defaults/pre-entreno.png";
            case AMINOACIDOS, VITAMINAS, ACCESORIOS -> "defaults/suplemento-default.png";
        };
    }

    public String getBucketName() {
        return bucketName;
    }
}
