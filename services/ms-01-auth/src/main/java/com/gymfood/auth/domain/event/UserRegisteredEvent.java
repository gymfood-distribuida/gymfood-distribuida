package com.gymfood.auth.domain.event;

/** Evento inmutable emitido cuando un usuario queda persistido. */
public record UserRegisteredEvent(String email, String fullName, String role) implements DomainEvent {

    @Override
    public String name() {
        return "USER_REGISTERED";
    }
}
