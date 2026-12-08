package com.gymfood.notifications.infrastructure.adapter.out.notification;

import com.gymfood.notifications.domain.model.NotificationRecord;
import com.gymfood.notifications.domain.port.out.NotificationHistoryPort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Adapter de historial en memoria. El orden sigue siendo el más reciente primero. */
public class InMemoryNotificationHistoryAdapter implements NotificationHistoryPort {

    private final List<NotificationRecord> history = Collections.synchronizedList(new ArrayList<>());

    @Override
    public void prepend(NotificationRecord record) {
        history.add(0, record);
    }

    @Override
    public List<NotificationRecord> findAll() {
        return List.copyOf(history);
    }
}
