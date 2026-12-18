package com.gymfood.notifications.infrastructure.adapter.in.rest.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Protege todas las rutas /api/internal/** exigiendo la cabecera X-Internal-Service-Key
 * validada en tiempo constante mediante MessageDigest.isEqual.
 */
public class InternalServiceKeyFilter extends OncePerRequestFilter {

    private final String expectedKey;

    public InternalServiceKeyFilter(String expectedKey) {
        this.expectedKey = expectedKey;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!request.getRequestURI().startsWith("/api/internal/")) {
            filterChain.doFilter(request, response);
            return;
        }

        String provided = request.getHeader("X-Internal-Service-Key");
        if (provided == null
                || expectedKey == null
                || expectedKey.isBlank()
                || !MessageDigest.isEqual(
                        provided.getBytes(StandardCharsets.UTF_8),
                        expectedKey.getBytes(StandardCharsets.UTF_8))) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Clave interna inválida o ausente\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
