package com.gymfood.auth.infrastructure.adapter.out.security;

import com.gymfood.auth.domain.port.out.TokenProviderPort;

/** Adapter: implementa {@link TokenProviderPort} delegando en {@link JwtService}. */
public class JwtTokenAdapter implements TokenProviderPort {

    private final JwtService jwtService;

    public JwtTokenAdapter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public String generate(String email, String role) {
        return jwtService.generateToken(email, role);
    }
}
