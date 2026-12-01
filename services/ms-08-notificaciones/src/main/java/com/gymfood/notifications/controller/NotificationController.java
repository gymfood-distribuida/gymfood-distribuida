
package com.gymfood.notifications.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymfood.notifications.dto.NotificationRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "http://localhost:4200")
public class NotificationController {

    private final RestClient restClient = RestClient.builder()
            .requestFactory(new SimpleClientHttpRequestFactory())
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final List<Map<String, Object>> history =
            Collections.synchronizedList(new ArrayList<>());

    @Value("${n8n.webhook.url}")
    private String n8nWebhookUrl;

    @Value("${n8n.webhook.token:}")
    private String n8nWebhookToken;

    @PostMapping("/welcome")
    public ResponseEntity<?> sendWelcome(
            @Valid @RequestBody NotificationRequest req) {

        String text = (req.message() != null && !req.message().isBlank())
                ? req.message()
                : "¡Bienvenido a GymFood, " + req.fullName()
                  + "! Tu cuenta (" + req.role() + ") está activa.";

        Map<String, Object> payload = Map.of(
                "event", "USER_REGISTERED",
                "email", req.email(),
                "fullName", req.fullName(),
                "role", req.role() != null ? req.role() : "CLIENTE",
                "message", text,
                "timestamp", LocalDateTime.now().toString()
        );

        String n8nStatus = "ENVIADO_A_N8N";

        try {
            String jsonBody = objectMapper.writeValueAsString(payload);

            restClient.post()
                    .uri(n8nWebhookUrl.trim())
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .headers(headers -> {
                        if (n8nWebhookToken != null
                                && !n8nWebhookToken.isBlank()) {
                            headers.set(
                                    "X-Gymfood-Token",
                                    n8nWebhookToken.trim()
                            );
                        }
                    })
                    .body(jsonBody)
                    .retrieve()
                    .toBodilessEntity();

        } catch (Exception e) {
            n8nStatus = "N8N_INACTIVO_O_EN_TEST (" + e.getMessage() + ")";
        }

        Map<String, Object> record = new LinkedHashMap<>(payload);
        record.put("status", n8nStatus);

        history.add(0, record);

        return ResponseEntity.ok(record);
    }

    @GetMapping
    public List<Map<String, Object>> getHistory() {
        return history;
    }
}
