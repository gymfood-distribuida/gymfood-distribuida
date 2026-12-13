package com.gymfood.inventario.infrastructure.out.client;

import com.gymfood.inventario.domain.model.AlertaCaducidad;
import com.gymfood.inventario.domain.port.out.CaducidadNotificationPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(name = "inventario.notifications.provider", havingValue = "http", matchIfMissing = true)
public class RestClientCaducidadNotificationAdapter implements CaducidadNotificationPort {

    private static final Logger log = LoggerFactory.getLogger(RestClientCaducidadNotificationAdapter.class);

    private final RestClient restClient;
    private final String notificationsExpiryUrl;
    private final String internalServiceKey;

    public RestClientCaducidadNotificationAdapter(
            RestClient.Builder restClientBuilder,
            @Value("${notifications.expiry.url}") String notificationsExpiryUrl,
            @Value("${gymfood.internal.service-key}") String internalServiceKey
    ) {
        this.restClient = restClientBuilder.build();
        this.notificationsExpiryUrl = notificationsExpiryUrl;
        this.internalServiceKey = internalServiceKey;
    }

    @Override
    public void enviarAlertaCaducidad(AlertaCaducidad alerta) {
        log.info("Enviando alerta de caducidad a ms-08 para producto {} lote {}", alerta.productoId(), alerta.numeroLote());
        restClient.post()
                .uri(notificationsExpiryUrl)
                .header("X-Internal-Key", internalServiceKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(alerta)
                .retrieve()
                .toBodilessEntity();
    }
}
