package com.gymfood.notifications.domain.port.in;

public record WelcomeCommand(String email, String fullName, String role, String message) {}
