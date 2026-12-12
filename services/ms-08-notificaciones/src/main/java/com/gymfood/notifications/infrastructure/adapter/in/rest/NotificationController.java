package com.gymfood.notifications.infrastructure.adapter.in.rest;

import com.gymfood.notifications.domain.model.NotificationRecord;
import com.gymfood.notifications.domain.port.in.GetNotificationHistoryUseCase;
import com.gymfood.notifications.domain.port.in.SendWelcomeUseCase;
import com.gymfood.notifications.domain.port.in.WelcomeCommand;
import com.gymfood.notifications.infrastructure.adapter.in.rest.dto.NotificationRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Adaptador REST. Rutas conservadas: POST /api/notifications/welcome y GET /api/notifications. */
@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(originPatterns = "*")
public class NotificationController {

    private final SendWelcomeUseCase sendWelcome;
    private final GetNotificationHistoryUseCase history;

    public NotificationController(SendWelcomeUseCase sendWelcome, GetNotificationHistoryUseCase history) {
        this.sendWelcome = sendWelcome;
        this.history = history;
    }

    @PostMapping("/welcome")
    public NotificationRecord sendWelcome(@Valid @RequestBody NotificationRequest request) {
        return sendWelcome.send(new WelcomeCommand(
                request.email(),
                request.fullName(),
                request.role(),
                request.message()
        ));
    }

    @GetMapping
    public List<NotificationRecord> getHistory() {
        return history.history();
    }
}
