package com.gymfood.notifications.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record NotificationRequest(
    @Email @NotBlank String email,
    @NotBlank String fullName,
    String role,
    String message
) {}