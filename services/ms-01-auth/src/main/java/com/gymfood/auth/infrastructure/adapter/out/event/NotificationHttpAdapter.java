package com.gymfood.auth.infrastructure.adapter.out.event;

import com.gymfood.auth.domain.event.UserRegisteredEvent;
import com.gymfood.auth.domain.port.out.NotificationPort;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Adapter: traduce {@link NotificationPort} a un POST HTTP hacia MS-08
 * ({@code /api/notifications/welcome}), que a su vez habla con n8n.
 * <p>
 * Construye {@link RestClient} a partir de {@link RestClient.Builder} inyectado por Spring
 * para propagar automáticamente las cabeceras W3C TraceContext ({@code traceparent}) en las trazas OpenTelemetry.
 */
public class NotificationHttpAdapter implements NotificationPort {

    private final RestClient restClient;
    private final String notificationsUrl;

    public NotificationHttpAdapter(RestClient.Builder restClientBuilder, String notificationsUrl) {
        this.restClient = restClientBuilder.build();
        this.notificationsUrl = notificationsUrl;
    }

    @Override
    public void notifyWelcome(UserRegisteredEvent event) {
        restClient.post()
                .uri(notificationsUrl)
                .body(Map.of(
                        "email", event.email(),
                        "fullName", event.fullName(),
                        "role", event.role()
                ))
                .retrieve()
                .toBodilessEntity();
    }
}
