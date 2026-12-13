package com.gymfood.catalogo.infrastructure.out.storage.s3;

import com.gymfood.catalogo.domain.model.CategoriaProducto;
import com.gymfood.catalogo.domain.port.out.MediaStoragePort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.util.UUID;

/**
 * Adaptador de almacenamiento multimedia en Amazon S3.
 */
@Component
@Profile("!test")
public class S3MediaStorageAdapter implements MediaStoragePort {

    private final S3Client s3Client;
    private final S3UrlResolver urlResolver;

    public S3MediaStorageAdapter(S3Client s3Client, S3UrlResolver urlResolver) {
        this.s3Client = s3Client;
        this.urlResolver = urlResolver;
    }

    @Override
    public String uploadProductImage(UUID productoId, String originalFilename, String contentType, byte[] content) {
        String key = urlResolver.validateAndBuildKey(productoId, contentType, content);

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(urlResolver.getBucketName())
                .key(key)
                .contentType(contentType)
                .build();

        s3Client.putObject(request, RequestBody.fromBytes(content));
        return key;
    }

    @Override
    public String resolveImageUrl(String imagenKey, CategoriaProducto categoria) {
        return urlResolver.resolveImageUrl(imagenKey, categoria);
    }
}
