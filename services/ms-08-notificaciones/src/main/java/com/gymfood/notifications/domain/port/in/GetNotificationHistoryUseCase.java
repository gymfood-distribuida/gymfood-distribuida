package com.gymfood.notifications.domain.port.in;

import com.gymfood.notifications.domain.model.NotificationRecord;

import java.util.List;

/** Puerto de entrada (ISP): solo la consulta del historial. */
public interface GetNotificationHistoryUseCase {
    List<NotificationRecord> history();
}
