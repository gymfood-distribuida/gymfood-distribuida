package com.gymfood.auth.infrastructure.adapter.in.rest;

import com.gymfood.auth.application.service.InvitationSagaService;
import com.gymfood.auth.application.service.ProfileSyncAndRevocationService;
import com.gymfood.auth.domain.exception.EmailAlreadyRegisteredException;
import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.infrastructure.adapter.in.rest.dto.CreateInvitationRequest;
import com.gymfood.auth.infrastructure.adapter.out.persistence.UserInvitationEntity;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminIdentityController {

    private final InvitationSagaService invitationSaga;
    private final ProfileSyncAndRevocationService userService;

    public AdminIdentityController(
            InvitationSagaService invitationSaga,
            ProfileSyncAndRevocationService userService
    ) {
        this.invitationSaga = invitationSaga;
        this.userService = userService;
    }

    @PostMapping("/invitations")
    @PreAuthorize("hasAnyRole('ADMIN', 'JEFE')")
    public ResponseEntity<?> createInvitation(
            Authentication authentication,
            @Valid @RequestBody CreateInvitationRequest request
    ) {
        try {
            UserInvitationEntity created = invitationSaga.createInvitation(
                    authentication.getName(),
                    request.email(),
                    request.role()
            );
            return ResponseEntity.ok(toInvitationSummary(created));
        } catch (AccessDeniedException ex) {
            return ResponseEntity.status(403).body(error(ex.getMessage()));
        } catch (EmailAlreadyRegisteredException | IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(error(ex.getMessage()));
        }
    }

    @GetMapping("/invitations")
    @PreAuthorize("hasAnyRole('ADMIN', 'JEFE')")
    public ResponseEntity<?> listInvitations() {
        var list = invitationSaga.listAll().stream().map(this::toInvitationSummary).toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping("/invitations/{id}/revoke")
    @PreAuthorize("hasAnyRole('ADMIN', 'JEFE')")
    public ResponseEntity<?> revokeInvitation(@PathVariable Long id, Authentication authentication) {
        try {
            UserInvitationEntity revoked = invitationSaga.revokeInvitation(id, authentication.getName());
            return ResponseEntity.ok(toInvitationSummary(revoked));
        } catch (AccessDeniedException ex) {
            return ResponseEntity.status(403).body(error(ex.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(error(ex.getMessage()));
        }
    }

    @PostMapping("/invitations/{id}/compensate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> compensateInvitation(@PathVariable Long id, Authentication authentication) {
        try {
            UserInvitationEntity compensated = invitationSaga.compensateInvitation(id, authentication.getName());
            return ResponseEntity.ok(toInvitationSummary(compensated));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(error(ex.getMessage()));
        }
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('ADMIN', 'JEFE')")
    public ResponseEntity<?> listUsers() {
        var users = userService.listAllUsers().stream()
                .map(u -> Map.of(
                        "id", u.id(),
                        "email", u.email(),
                        "fullName", u.fullName(),
                        "role", u.role().name(),
                        "status", u.status().name(),
                        "tokenVersion", u.tokenVersion()
                ))
                .toList();
        return ResponseEntity.ok(users);
    }

    @PatchMapping("/users/{email}/deactivate")
    @PreAuthorize("hasAnyRole('ADMIN', 'JEFE')")
    public ResponseEntity<?> deactivateUser(@PathVariable String email, Authentication authentication) {
        try {
            User updated = userService.deactivateUser(email, authentication.getName());
            return ResponseEntity.ok(Map.of(
                    "email", updated.email(),
                    "role", updated.role().name(),
                    "status", updated.status().name(),
                    "tokenVersion", updated.tokenVersion()
            ));
        } catch (AccessDeniedException ex) {
            return ResponseEntity.status(403).body(error(ex.getMessage()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(error(ex.getMessage()));
        }
    }

    private Map<String, Object> toInvitationSummary(UserInvitationEntity inv) {
        return Map.of(
                "id", inv.getId(),
                "email", inv.getEmail(),
                "role", inv.getRole(),
                "sagaState", inv.getSagaState().name(),
                "attemptCount", inv.getAttemptCount(),
                "invitedBy", inv.getInvitedByEmail(),
                "expiresAt", inv.getExpiresAt().toString(),
                "lastError", inv.getLastError() == null ? "" : inv.getLastError()
        );
    }

    private Map<String, String> error(String message) {
        return Map.of("error", message, "message", message);
    }
}