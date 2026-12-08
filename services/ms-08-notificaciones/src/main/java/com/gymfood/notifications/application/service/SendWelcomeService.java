package com.gymfood.notifications.application.service;

import com.gymfood.notifications.domain.event.NotificationRequestedEvent;
import com.gymfood.notifications.domain.model.NotificationMessage;
import com.gymfood.notifications.domain.model.NotificationRecord;
import com.gymfood.notifications.domain.port.in.SendWelcomeUseCase;
import com.gymfood.notifications.domain.port.in.WelcomeCommand;
import com.gymfood.notifications.domain.port.out.NotificationChannelStrategy;
import com.gymfood.notifications.domain.port.out.NotificationHistoryPort;

import java.util.List;

/**
 * Caso de uso de envío de bienvenida.
 * <ul>
 *   <li>SOLID (SRP): construye el evento/mensaje de bienvenida, lo despacha a los canales y registra el historial.</li>
 *   <li>SOLID (DIP): depende únicamente de los puertos {@link NotificationHistoryPort} y {@link NotificationChannelStrategy}.</li>
 *   <li>Observer / Event Publisher + Strategy (SOLID: OCP): recorre {@code List<NotificationChannelStrategy>} para
 *       despachar a nuevos canales sin modificar este servicio.</li>
 * </ul>
 */
public final class SendWelcomeService implements SendWelcomeUseCase {

    private final NotificationHistoryPort history;
    private final List<NotificationChannelStrategy> channels;

    public SendWelcomeService(NotificationHistoryPort history, List<NotificationChannelStrategy> channels) {
        this.history = history;
        this.channels = List.copyOf(channels);
    }

    @Override
    public NotificationRecord send(WelcomeCommand command) {
        NotificationRequestedEvent requestedEvent = new NotificationRequestedEvent(
                command.email(),
                command.fullName(),
                command.role(),
                command.message()
        );
        NotificationMessage message = NotificationMessage.from(requestedEvent);
        String status = "PENDIENTE";
        for (NotificationChannelStrategy channel : channels) {
            status = channel.deliver(message);
        }

        NotificationRecord record = new NotificationRecord(
                message.event(),
                message.email(),
                message.fullName(),
                message.role(),
                message.message(),
                message.timestamp(),
                status
        );
        history.prepend(record);
        return record;
    }
}
