package com.gymfood.notifications.domain.port.out;

import com.gymfood.notifications.domain.model.NotificationRecord;

import java.util.List;

/** Puerto de salida (DIP): el caso de uso no sabe si el historial es memoria o base de datos. */
public interface NotificationHistoryPort {
    void prepend(NotificationRecord record);
    List<NotificationRecord> findAll();
}
