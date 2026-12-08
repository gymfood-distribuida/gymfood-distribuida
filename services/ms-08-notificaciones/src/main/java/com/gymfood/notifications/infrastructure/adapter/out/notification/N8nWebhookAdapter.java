package com.gymfood.notifications.infrastructure.adapter.out.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymfood.notifications.domain.model.NotificationMessage;
import com.gymfood.notifications.domain.port.out.WebhookPort;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Adapter: traduce {@link WebhookPort} al webhook de n8n (cabecera X-Gymfood-Token incluida).
 * Usa {@link RestClient.Builder} inyectado por Spring para propagar contexto de trazabilidad W3C.
 * Un fallo de red no se propaga: se devuelve el mensaje para marcarlo como N8N inactivo.
 */
public class N8nWebhookAdapter implements WebhookPort {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String webhookUrl;
    private final String webhookToken;

    public N8nWebhookAdapter(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            String webhookUrl,
            String webhookToken
    ) {
        this.restClient = restClientBuilder
                .requestFactory(new SimpleClientHttpRequestFactory())
                .build();
        this.objectMapper = objectMapper;
        this.webhookUrl = webhookUrl;
        this.webhookToken = webhookToken;
    }

    @Override
    public String send(NotificationMessage message) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("event", message.event());
        payload.put("email", message.email());
        payload.put("fullName", message.fullName());
        payload.put("role", message.role());
        payload.put("message", message.message());
        payload.put("timestamp", message.timestamp());

        try {
            String jsonBody = objectMapper.writeValueAsString(payload);
            restClient.post()
                    .uri(webhookUrl.trim())
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .headers(headers -> {
                        if (webhookToken != null && !webhookToken.isBlank()) {
                            headers.set("X-Gymfood-Token", webhookToken.trim());
                        }
                    })
                    .body(jsonBody)
                    .retrieve()
                    .toBodilessEntity();
            return null;
        } catch (Exception ex) {
            return ex.getMessage();
        }
    }
}
