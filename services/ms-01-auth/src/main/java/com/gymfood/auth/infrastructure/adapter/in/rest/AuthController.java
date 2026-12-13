package com.gymfood.auth.infrastructure.adapter.in.rest;

import com.gymfood.auth.application.service.InvitationSagaService;
import com.gymfood.auth.application.service.ProfileSyncAndRevocationService;
import com.gymfood.auth.domain.exception.EmailAlreadyRegisteredException;
import com.gymfood.auth.domain.exception.InvalidCredentialsException;
import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.port.in.AuthResult;
import com.gymfood.auth.domain.port.in.LoginCommand;
import com.gymfood.auth.domain.port.in.LoginUserUseCase;
import com.gymfood.auth.domain.port.in.RegisterCommand;
import com.gymfood.auth.domain.port.in.RegisterUserUseCase;
import com.gymfood.auth.infrastructure.adapter.in.rest.dto.AcceptInvitationRequest;
import com.gymfood.auth.infrastructure.adapter.in.rest.dto.AuthResponse;
import com.gymfood.auth.infrastructure.adapter.in.rest.dto.LoginRequest;
import com.gymfood.auth.infrastructure.adapter.in.rest.dto.RegisterRequest;
import com.gymfood.auth.infrastructure.adapter.in.rest.dto.SyncProfileRequest;
import com.gymfood.auth.infrastructure.adapter.out.security.AuthenticatedUserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final RegisterUserUseCase registerUser;
    private final LoginUserUseCase loginUser;
    private final InvitationSagaService invitationSaga;
    private final ProfileSyncAndRevocationService profileSync;

    public AuthController(
            RegisterUserUseCase registerUser,
            LoginUserUseCase loginUser,
            InvitationSagaService invitationSaga,
            ProfileSyncAndRevocationService profileSync
    ) {
        this.registerUser = registerUser;
        this.loginUser = loginUser;
        this.invitationSaga = invitationSaga;
        this.profileSync = profileSync;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        try {
            AuthResult result = registerUser.register(new RegisterCommand(
                    request.fullName(),
                    request.email(),
                    request.password(),
                    request.role()
            ));
            return ResponseEntity.ok(toResponse(result));
        } catch (EmailAlreadyRegisteredException | IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(error(ex.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        try {
            AuthResult result = loginUser.login(new LoginCommand(request.email(), request.password()));
            return ResponseEntity.ok(toResponse(result));
        } catch (InvalidCredentialsException ex) {
            return ResponseEntity.status(401).body(error(ex.getMessage()));
        }
    }

    @PostMapping("/invitations/accept")
    public ResponseEntity<?> acceptInvitation(@Valid @RequestBody AcceptInvitationRequest request) {
        try {
            User created = invitationSaga.acceptInvitation(
                    request.token(),
                    request.email(),
                    request.fullName(),
                    request.password()
            );
            return ResponseEntity.ok(Map.of(
                    "id", created.id(),
                    "email", created.email(),
                    "fullName", created.fullName(),
                    "role", created.role().name(),
                    "status", created.status().name()
            ));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(error(ex.getMessage()));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(error(ex.getMessage()));
        }
    }

    @PostMapping("/sync-profile")
    public ResponseEntity<?> syncProfile(
            Authentication authentication,
            @RequestBody(required = false) SyncProfileRequest request
    ) {
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUserPrincipal principal)) {
            return ResponseEntity.status(401).body(error("Autenticación requerida"));
        }
        try {
            String fullName = request != null ? request.fullName() : null;
            User synced = profileSync.syncClientProfile(
                    principal.sub(),
                    principal.email(),
                    principal.emailVerified(),
                    fullName
            );
            return ResponseEntity.ok(Map.of(
                    "id", synced.id(),
                    "email", synced.email(),
                    "fullName", synced.fullName(),
                    "role", synced.role().name(),
                    "status", synced.status().name()
            ));
        } catch (AccessDeniedException ex) {
            return ResponseEntity.status(403).body(error(ex.getMessage()));
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUserPrincipal principal)) {
            return ResponseEntity.status(401).body(error("Autenticación requerida"));
        }
        return ResponseEntity.ok(Map.of(
                "sub", principal.sub() == null ? "" : principal.sub(),
                "email", principal.email() == null ? "" : principal.email(),
                "role", principal.role(),
                "tokenVersion", principal.tokenVersion(),
                "synced", principal.syncedInDatabase()
        ));
    }

    private AuthResponse toResponse(AuthResult result) {
        return new AuthResponse(result.token(), result.email(), result.fullName(), result.role());
    }

    private Map<String, String> error(String message) {
        return Map.of("error", message, "message", message);
    }
}