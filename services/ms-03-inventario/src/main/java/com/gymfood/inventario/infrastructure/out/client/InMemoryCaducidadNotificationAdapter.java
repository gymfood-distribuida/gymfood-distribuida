package com.gymfood.inventario.infrastructure.out.client;

import com.gymfood.inventario.domain.model.AlertaCaducidad;
import com.gymfood.inventario.domain.port.out.CaducidadNotificationPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
@ConditionalOnProperty(name = "inventario.notifications.provider", havingValue = "memory")
public class InMemoryCaducidadNotificationAdapter implements CaducidadNotificationPort {

    private final List<AlertaCaducidad> alertasEnviadas = new CopyOnWriteArrayList<>();

    @Override
    public void enviarAlertaCaducidad(AlertaCaducidad alerta) {
        alertasEnviadas.add(alerta);
    }

    public List<AlertaCaducidad> getAlertasEnviadas() {
        return List.copyOf(alertasEnviadas);
    }

    public void clear() {
        alertasEnviadas.clear();
    }
}
