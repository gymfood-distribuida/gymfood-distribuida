package com.gymfood.auth.domain.port.out;

import com.gymfood.auth.domain.event.UserRegisteredEvent;

/** Puerto de salida hacia el microservicio de notificaciones. */
public interface NotificationPort {
    void notifyWelcome(UserRegisteredEvent event);
}
