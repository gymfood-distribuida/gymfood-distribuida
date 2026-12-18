package com.gymfood.notifications.domain.port.in;

import com.gymfood.notifications.domain.model.NotificationRecord;

/** Puerto de entrada (ISP): solo el envío de bienvenida. */
public interface SendWelcomeUseCase {
    NotificationRecord send(WelcomeCommand command);
}
