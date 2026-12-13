package com.gymfood.catalogo.infrastructure.out.storage.s3;

import com.gymfood.catalogo.domain.model.CategoriaProducto;
import com.gymfood.catalogo.domain.port.out.MediaStoragePort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Adaptador S3 en memoria para el perfil test.
 */
@Component
@Profile("test")
public class InMemoryMediaStorageAdapter implements MediaStoragePort {

    private final S3UrlResolver urlResolver;
    private final Map<String, byte[]> files = new ConcurrentHashMap<>();

    public InMemoryMediaStorageAdapter(S3UrlResolver urlResolver) {
        this.urlResolver = urlResolver;
    }

    @Override
    public String uploadProductImage(UUID productoId, String originalFilename, String contentType, byte[] content) {
        String key = urlResolver.validateAndBuildKey(productoId, contentType, content);
        files.put(key, content);
        return key;
    }

    @Override
    public String resolveImageUrl(String imagenKey, CategoriaProducto categoria) {
        return urlResolver.resolveImageUrl(imagenKey, categoria);
    }

    public boolean exists(String key) {
        return files.containsKey(key);
    }
}
