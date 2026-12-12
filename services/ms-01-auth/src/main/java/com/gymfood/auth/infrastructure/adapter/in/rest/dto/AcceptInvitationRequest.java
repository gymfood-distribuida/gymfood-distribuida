package com.gymfood.auth.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AcceptInvitationRequest(
        @NotBlank String token,
        @NotBlank @Email String email,
        @NotBlank String fullName,
        @NotBlank String password
) {}