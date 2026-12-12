package com.gymfood.auth.domain.event;

/** Marcador de eventos de dominio. El publicador no conoce los canales concretos (OCP). */
public interface DomainEvent {
    String name();
}
