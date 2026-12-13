package com.gymfood.catalogo.infrastructure.out.storage.s3;

import com.gymfood.catalogo.domain.exception.ArchivoInvalidoException;
import com.gymfood.catalogo.domain.model.CategoriaProducto;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class S3UrlResolverTest {

    private final S3UrlResolver resolver = new S3UrlResolver("gymfood-media-bucket");

    @Test
    void deberiaResolverUrlPorDefectoSegunCategoriaCuandoImagenKeyEsNulo() {
        assertThat(resolver.resolveImageUrl(null, CategoriaProducto.PROTEINAS))
                .isEqualTo("https://gymfood-media-bucket.s3.amazonaws.com/defaults/proteina.png");
        assertThat(resolver.resolveImageUrl(null, CategoriaProducto.CREATINAS))
                .isEqualTo("https://gymfood-media-bucket.s3.amazonaws.com/defaults/creatina.png");
        assertThat(resolver.resolveImageUrl("", CategoriaProducto.PRE_ENTRENOS))
                .isEqualTo("https://gymfood-media-bucket.s3.amazonaws.com/defaults/pre-entreno.png");
        assertThat(resolver.resolveImageUrl(null, CategoriaProducto.VITAMINAS))
                .isEqualTo("https://gymfood-media-bucket.s3.amazonaws.com/defaults/suplemento-default.png");
        assertThat(resolver.resolveImageUrl(null, CategoriaProducto.AMINOACIDOS))
                .isEqualTo("https://gymfood-media-bucket.s3.amazonaws.com/defaults/suplemento-default.png");
        assertThat(resolver.resolveImageUrl(null, CategoriaProducto.ACCESORIOS))
                .isEqualTo("https://gymfood-media-bucket.s3.amazonaws.com/defaults/suplemento-default.png");
    }

    @Test
    void deberiaResolverUrlDeImagenPersonalizadaCuandoExisteImagenKey() {
        String url = resolver.resolveImageUrl("productos/abc/foto.webp", CategoriaProducto.PROTEINAS);
        assertThat(url).isEqualTo("https://gymfood-media-bucket.s3.amazonaws.com/productos/abc/foto.webp");
    }

    @Test
    void deberiaValidarFormatoYTamanoDeImagen() {
        UUID id = UUID.randomUUID();
        String key = resolver.validateAndBuildKey(id, "image/png", new byte[]{1, 2, 3});
        assertThat(key).startsWith("productos/" + id + "/").endsWith(".png");

        assertThatThrownBy(() -> resolver.validateAndBuildKey(id, "application/pdf", new byte[]{1, 2, 3}))
                .isInstanceOf(ArchivoInvalidoException.class);

        byte[] oversized = new byte[S3UrlResolver.MAX_FILE_SIZE_BYTES + 1];
        assertThatThrownBy(() -> resolver.validateAndBuildKey(id, "image/jpeg", oversized))
                .isInstanceOf(ArchivoInvalidoException.class);
    }
}
