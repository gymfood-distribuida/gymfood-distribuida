package com.gymfood.auth.infrastructure.adapter.in.rest.dto;

public record AuthResponse(
        String token,
        String email,
        String fullName,
        String role
) {}
