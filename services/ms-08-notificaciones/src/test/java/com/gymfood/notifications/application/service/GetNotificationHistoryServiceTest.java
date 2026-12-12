package com.gymfood.notifications.application.service;

import com.gymfood.notifications.domain.model.NotificationMessage;
import com.gymfood.notifications.domain.model.NotificationRecord;
import com.gymfood.notifications.domain.port.out.NotificationHistoryPort;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GetNotificationHistoryServiceTest {

    @Test
    void returnsAllRecordedNotifications() {
        NotificationRecord sample = new NotificationRecord(
                "USER_REGISTERED",
                "ana@gymfood.com",
                "Ana Perez",
                "CLIENTE",
                "Bienvenida",
                "2026-12-02T10:00:00",
                "ENVIADO_A_N8N"
        );
        NotificationHistoryPort port = new NotificationHistoryPort() {
            @Override public void prepend(NotificationRecord record) {}
            @Override public List<NotificationRecord> findAll() { return List.of(sample); }
        };

        GetNotificationHistoryService service = new GetNotificationHistoryService(port);
        List<NotificationRecord> result = service.history();

        assertEquals(1, result.size());
        assertEquals("ana@gymfood.com", result.get(0).email());
    }

    @Test
    void factoryRejectsInvalidEmail() {
        assertThrows(IllegalArgumentException.class, () ->
                NotificationMessage.createWelcome("correo-invalido", "Ana", "CLIENTE", null));
    }
}
