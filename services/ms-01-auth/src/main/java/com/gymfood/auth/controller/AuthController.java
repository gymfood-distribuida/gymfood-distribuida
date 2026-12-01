package com.gymfood.auth.controller;

import com.gymfood.auth.dto.AuthDtos.*;
import com.gymfood.auth.model.User;
import com.gymfood.auth.repository.UserRepository;
import com.gymfood.auth.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RestClient restClient = RestClient.create();

    @Value("${notifications.service.url}")
    private String notificationsUrl;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            return ResponseEntity.badRequest().body(Map.of("error", "El correo ya está registrado"));
        }

        User user = new User();
        user.setFullName(request.fullName());
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(request.role() != null && !request.role().isBlank() ? request.role() : "CLIENTE");
        userRepository.save(user);

        // Disparar evento de bienvenida hacia MS-08 (n8n) sin bloquear el registro si MS-08 está apagado
        try {
            restClient.post()
                .uri(notificationsUrl)
                .body(Map.of(
                    "email", user.getEmail(),
                    "fullName", user.getFullName(),
                    "role", user.getRole()
                ))
                .retrieve()
                .toBodilessEntity();
        } catch (Exception e) {
            System.out.println("Aviso: MS-08 no respondió aún (" + e.getMessage() + ")");
        }

        String token = jwtService.generateToken(user.getEmail(), user.getRole());
        return ResponseEntity.ok(new AuthResponse(token, user.getEmail(), user.getFullName(), user.getRole()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        return userRepository.findByEmail(request.email())
            .filter(u -> passwordEncoder.matches(request.password(), u.getPassword()))
            .map(u -> {
                String token = jwtService.generateToken(u.getEmail(), u.getRole());
                return ResponseEntity.ok((Object) new AuthResponse(token, u.getEmail(), u.getFullName(), u.getRole()));
            })
            .orElseGet(() -> ResponseEntity.status(401).body(Map.of("error", "Credenciales inválidas")));
    }
}