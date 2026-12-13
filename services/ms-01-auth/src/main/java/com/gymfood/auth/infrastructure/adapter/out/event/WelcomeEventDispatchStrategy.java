package com.gymfood.auth.infrastructure.adapter.out.event;

import com.gymfood.auth.domain.event.DomainEvent;
import com.gymfood.auth.domain.event.UserRegisteredEvent;
import com.gymfood.auth.domain.port.out.EventDispatchStrategy;
import com.gymfood.auth.domain.port.out.NotificationPort;

/**
 * Strategy concreta del evento de registro. Un fallo de MS-08 no revierte el alta:
 * el registro ya persistió y el token se sigue emitiendo.
 */
public class WelcomeEventDispatchStrategy implements EventDispatchStrategy {

    private final NotificationPort notificationPort;

    public WelcomeEventDispatchStrategy(NotificationPort notificationPort) {
        this.notificationPort = notificationPort;
    }

    @Override
    public boolean supports(DomainEvent event) {
        return event instanceof UserRegisteredEvent;
    }

    @Override
    public void dispatch(DomainEvent event) {
        if (!(event instanceof UserRegisteredEvent registered)) {
            return;
        }
        try {
            notificationPort.notifyWelcome(registered);
        } catch (Exception ex) {
            System.out.println("Aviso: MS-08 no respondió aún (" + ex.getMessage() + ")");
        }
    }
}
