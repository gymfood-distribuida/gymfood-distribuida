package com.gymfood.auth.infrastructure.adapter.out.event;

import com.gymfood.auth.domain.event.UserRegisteredEvent;
import com.gymfood.auth.domain.port.out.NotificationPort;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Adapter: traduce {@link NotificationPort} a un POST HTTP hacia MS-08
 * ({@code /api/notifications/welcome}), que a su vez habla con n8n.
 */
public class NotificationHttpAdapter implements NotificationPort {

    private final RestClient restClient = RestClient.create();
    private final String notificationsUrl;

    public NotificationHttpAdapter(String notificationsUrl) {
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
