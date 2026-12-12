package com.gymfood.auth.domain.port.out;

import com.gymfood.auth.domain.event.DomainEvent;

/**
 * Strategy (OCP): cada implementación despacha un tipo de evento por un canal.
 * El caso de uso recibe {@code List<EventDispatchStrategy>} y no se modifica al agregar canales.
 */
public interface EventDispatchStrategy {
    boolean supports(DomainEvent event);
    void dispatch(DomainEvent event);
}
