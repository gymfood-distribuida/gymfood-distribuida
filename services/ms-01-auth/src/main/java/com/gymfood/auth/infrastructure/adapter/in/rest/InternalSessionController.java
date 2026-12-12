package com.gymfood.auth.infrastructure.adapter.in.rest;

import com.gymfood.auth.application.service.ProfileSyncAndRevocationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Endpoint interno para que los microservicios validen vigencia y rol autoritativo en PostgreSQL.
 * Ventana máxima de propagación de revocación documentada: <= 15s si el consumidor usa caché corta.
 */
@RestController
@RequestMapping("/api/internal/sessions")
public class InternalSessionController {

    private final ProfileSyncAndRevocationService sessionService;
    private final int maxCacheSeconds;

    public InternalSessionController(
            ProfileSyncAndRevocationService sessionService,
            @Value("${gymfood.revocation.downstream-max-cache-seconds:15}") int maxCacheSeconds
    ) {
        this.sessionService = sessionService;
        this.maxCacheSeconds = maxCacheSeconds;
    }

    @GetMapping("/validate")
    public ResponseEntity<?> validate(
            @RequestParam(required = false) String sub,
            @RequestParam(required = false) String email
    ) {
        return sessionService.findActiveBySubjectOrEmail(sub, email)
                .<ResponseEntity<?>>map(user -> ResponseEntity.ok(Map.of(
                        "active", true,
                        "email", user.email(),
                        "role", user.role().name(),
                        "tokenVersion", user.tokenVersion(),
                        "maxCacheSeconds", maxCacheSeconds
                )))
                .orElseGet(() -> ResponseEntity.status(401).body(Map.of(
                        "active", false,
                        "reason", "USER_INACTIVE_OR_NOT_FOUND"
                )));
    }
}