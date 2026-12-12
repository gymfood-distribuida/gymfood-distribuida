package com.gymfood.notifications.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymfood.notifications.application.service.DispatchInvitationService;
import com.gymfood.notifications.application.service.GetNotificationHistoryService;
import com.gymfood.notifications.application.service.SendWelcomeService;
import com.gymfood.notifications.domain.port.in.DispatchInvitationUseCase;
import com.gymfood.notifications.domain.port.in.GetNotificationHistoryUseCase;
import com.gymfood.notifications.domain.port.in.SendWelcomeUseCase;
import com.gymfood.notifications.domain.port.out.NotificationChannelStrategy;
import com.gymfood.notifications.domain.port.out.NotificationHistoryPort;
import com.gymfood.notifications.domain.port.out.WebhookPort;
import com.gymfood.notifications.infrastructure.adapter.in.rest.security.InternalServiceKeyFilter;
import com.gymfood.notifications.infrastructure.adapter.out.notification.InMemoryNotificationHistoryAdapter;
import com.gymfood.notifications.infrastructure.adapter.out.notification.N8nWebhookAdapter;
import com.gymfood.notifications.infrastructure.adapter.out.notification.N8nWebhookChannelStrategy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.client.RestClient;

import java.util.List;

/** Cableado Spring de los puertos de notificaciones. El dominio no importa Spring. */
@Configuration
public class BeanConfiguration {

    @Bean
    public NotificationHistoryPort notificationHistoryPort() {
        return new InMemoryNotificationHistoryAdapter();
    }

    @Bean
    public WebhookPort webhookPort(
            RestClient.Builder restClientBuilder,
            @Value("${n8n.webhook.url}") String webhookUrl,
            @Value("${n8n.webhook.token:}") String webhookToken
    ) {
        return new N8nWebhookAdapter(restClientBuilder, new ObjectMapper(), webhookUrl, webhookToken);
    }

    @Bean
    public NotificationChannelStrategy n8nWebhookChannelStrategy(WebhookPort webhookPort) {
        return new N8nWebhookChannelStrategy(webhookPort);
    }

    @Bean
    public SendWelcomeUseCase sendWelcomeUseCase(
            NotificationHistoryPort history,
            List<NotificationChannelStrategy> channels
    ) {
        return new SendWelcomeService(history, channels);
    }

    @Bean
    public GetNotificationHistoryUseCase getNotificationHistoryUseCase(NotificationHistoryPort history) {
        return new GetNotificationHistoryService(history);
    }

    @Bean
    public DispatchInvitationUseCase dispatchInvitationUseCase(WebhookPort webhookPort) {
        return new DispatchInvitationService(webhookPort);
    }

    @Bean
    public FilterRegistrationBean<InternalServiceKeyFilter> internalServiceKeyFilterRegistration(
            @Value("${gymfood.internal.service-key:gymfood-local-internal-key-2026}") String internalServiceKey
    ) {
        FilterRegistrationBean<InternalServiceKeyFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new InternalServiceKeyFilter(internalServiceKey));
        registration.addUrlPatterns("/api/internal/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }
}
