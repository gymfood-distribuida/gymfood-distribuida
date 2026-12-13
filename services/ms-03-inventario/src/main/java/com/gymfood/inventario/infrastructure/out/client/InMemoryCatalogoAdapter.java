package com.gymfood.inventario.infrastructure.out.client;

import com.gymfood.inventario.domain.model.EstadoProductoCatalogo;
import com.gymfood.inventario.domain.port.out.CatalogoNotificationPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
@ConditionalOnProperty(name = "inventario.catalogo.provider", havingValue = "memory")
public class InMemoryCatalogoAdapter implements CatalogoNotificationPort {

    private final List<CambioEstadoCatalogo> eventos = new CopyOnWriteArrayList<>();

    @Override
    public void notificarEstadoProducto(String productoId, EstadoProductoCatalogo estado) {
        eventos.add(new CambioEstadoCatalogo(productoId, estado));
    }

    public List<CambioEstadoCatalogo> getEventos() {
        return List.copyOf(eventos);
    }

    public void clear() {
        eventos.clear();
    }

    public record CambioEstadoCatalogo(String productoId, EstadoProductoCatalogo estado) {
    }
}
