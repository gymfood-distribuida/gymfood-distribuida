package com.gymfood.auth.domain.port.in;

public record AuthResult(String token, String email, String fullName, String role) {}
