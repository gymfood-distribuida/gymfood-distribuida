package com.gymfood.notifications.application.service;

import com.gymfood.notifications.domain.model.NotificationMessage;
import com.gymfood.notifications.domain.model.NotificationRecord;
import com.gymfood.notifications.domain.port.in.WelcomeCommand;
import com.gymfood.notifications.domain.port.out.NotificationChannelStrategy;
import com.gymfood.notifications.domain.port.out.NotificationHistoryPort;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SendWelcomeServiceTest {

    @Test
    void welcomeUsesEveryChannelAndPrependsHistory() {
        List<NotificationRecord> stored = new ArrayList<>();
        List<String> channels = new ArrayList<>();
        NotificationHistoryPort history = new NotificationHistoryPort() {
            @Override public void prepend(NotificationRecord record) { stored.add(0, record); }
            @Override public List<NotificationRecord> findAll() { return List.copyOf(stored); }
        };
        NotificationChannelStrategy first = new NotificationChannelStrategy() {
            @Override public String channel() { return "a"; }
            @Override public String deliver(NotificationMessage message) {
                channels.add("a");
                return "ENVIADO_A_N8N";
            }
        };
        NotificationChannelStrategy second = new NotificationChannelStrategy() {
            @Override public String channel() { return "b"; }
            @Override public String deliver(NotificationMessage message) {
                channels.add("b");
                return "N8N_INACTIVO_O_EN_TEST (down)";
            }
        };

        var service = new SendWelcomeService(history, List.of(first, second));
        NotificationRecord result = service.send(new WelcomeCommand("ana@gymfood.com", "Ana", null, null));

        assertEquals("USER_REGISTERED", result.event());
        assertEquals("CLIENTE", result.role());
        assertTrue(result.message().contains("Ana"));
        assertEquals("N8N_INACTIVO_O_EN_TEST (down)", result.status());
        assertEquals(List.of("a", "b"), channels);
        assertEquals(1, history.findAll().size());
    }
}
