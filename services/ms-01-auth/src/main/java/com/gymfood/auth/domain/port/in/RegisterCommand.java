package com.gymfood.auth.domain.port.in;

public record RegisterCommand(String fullName, String email, String password, String role) {}
