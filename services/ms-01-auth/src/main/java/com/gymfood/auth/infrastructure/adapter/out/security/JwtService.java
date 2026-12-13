package com.gymfood.auth.infrastructure.adapter.out.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

public class JwtService {

    private final String secret;
    private final long expiration;

    public JwtService(String secret, long expiration) {
        this.secret = secret;
        this.expiration = expiration;
    }

    public String generateToken(String email, String role) {
        return generateToken(email, role, 1L, null);
    }

    public String generateToken(String email, String role, long tokenVersion, String sub) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        var builder = Jwts.builder()
                .subject(email)
                .claim("email", email)
                .claim("email_verified", true)
                .claim("role", role)
                .claim("token_version", tokenVersion)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(key);
        if (sub != null && !sub.isBlank()) {
            builder.claim("cognito_sub", sub);
        }
        return builder.compact();
    }

    public Claims parseAndVerify(String token) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}