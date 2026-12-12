package com.gymfood.auth.infrastructure.adapter.out.security;

import java.security.Principal;

public record AuthenticatedUserPrincipal(
        String sub,
        String email,
        boolean emailVerified,
        String role,
        long tokenVersion,
        boolean syncedInDatabase
) implements Principal {

    @Override
    public String getName() {
        return email != null ? email : sub;
    }
}