package com.gymfood.inventario.infrastructure.out.client;

import com.gymfood.inventario.domain.model.EstadoProductoCatalogo;
import com.gymfood.inventario.domain.port.out.CatalogoNotificationPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
@ConditionalOnProperty(name = "inventario.catalogo.provider", havingValue = "http", matchIfMissing = true)
public class RestClientCatalogoAdapter implements CatalogoNotificationPort {

    private static final Logger log = LoggerFactory.getLogger(RestClientCatalogoAdapter.class);

    private final RestClient restClient;
    private final String internalServiceKey;

    public RestClientCatalogoAdapter(
            RestClient.Builder restClientBuilder,
            @Value("${catalogo.internal.url:http://ms-02-catalogo:8082}") String catalogoBaseUrl,
            @Value("${gymfood.internal.service-key}") String internalServiceKey
    ) {
        this.restClient = restClientBuilder.baseUrl(catalogoBaseUrl).build();
        this.internalServiceKey = internalServiceKey;
    }

    @Override
    public void notificarEstadoProducto(String productoId, EstadoProductoCatalogo estado) {
        log.info("Notificando estado {} a ms-02-catalogo para producto {}", estado, productoId);
        restClient.patch()
                .uri("/api/internal/catalogo/productos/{productoId}/estado", productoId)
                .header("X-Internal-Key", internalServiceKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("estado", estado.name()))
                .retrieve()
                .toBodilessEntity();
    }
}
