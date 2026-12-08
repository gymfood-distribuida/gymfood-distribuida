package com.gymfood.notifications.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record NotificationRequest(
        @Email @NotBlank String email,
        @NotBlank String fullName,
        String role,
        String message
) {}
