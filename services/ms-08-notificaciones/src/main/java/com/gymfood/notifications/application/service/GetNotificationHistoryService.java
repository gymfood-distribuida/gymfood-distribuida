package com.gymfood.notifications.application.service;

import com.gymfood.notifications.domain.model.NotificationRecord;
import com.gymfood.notifications.domain.port.in.GetNotificationHistoryUseCase;
import com.gymfood.notifications.domain.port.out.NotificationHistoryPort;

import java.util.List;

/** SRP: solo lee el historial. */
public final class GetNotificationHistoryService implements GetNotificationHistoryUseCase {

    private final NotificationHistoryPort history;

    public GetNotificationHistoryService(NotificationHistoryPort history) {
        this.history = history;
    }

    @Override
    public List<NotificationRecord> history() {
        return history.findAll();
    }
}
