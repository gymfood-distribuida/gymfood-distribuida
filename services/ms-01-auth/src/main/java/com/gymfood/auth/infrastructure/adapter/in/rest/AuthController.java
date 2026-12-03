package com.gymfood.auth.infrastructure.adapter.in.rest;

import com.gymfood.auth.domain.exception.EmailAlreadyRegisteredException;
import com.gymfood.auth.domain.exception.InvalidCredentialsException;
import com.gymfood.auth.domain.port.in.AuthResult;
import com.gymfood.auth.domain.port.in.LoginCommand;
import com.gymfood.auth.domain.port.in.LoginUserUseCase;
import com.gymfood.auth.domain.port.in.RegisterCommand;
import com.gymfood.auth.domain.port.in.RegisterUserUseCase;
import com.gymfood.auth.infrastructure.adapter.in.rest.dto.AuthResponse;
import com.gymfood.auth.infrastructure.adapter.in.rest.dto.LoginRequest;
import com.gymfood.auth.infrastructure.adapter.in.rest.dto.RegisterRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Adaptador de entrada REST. Las rutas /api/auth/register y /api/auth/login se mantienen. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final RegisterUserUseCase registerUser;
    private final LoginUserUseCase loginUser;

    public AuthController(RegisterUserUseCase registerUser, LoginUserUseCase loginUser) {
        this.registerUser = registerUser;
        this.loginUser = loginUser;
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

    private AuthResponse toResponse(AuthResult result) {
        return new AuthResponse(result.token(), result.email(), result.fullName(), result.role());
    }

    private Map<String, String> error(String message) {
        return Map.of("error", message, "message", message);
    }
}
