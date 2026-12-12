package com.gymfood.auth.infrastructure.adapter.out.security;

import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public class LocalBearerAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepositoryPort users;

    public LocalBearerAuthenticationFilter(JwtService jwtService, UserRepositoryPort users) {
        this.jwtService = jwtService;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")
                || SecurityContextHolder.getContext().getAuthentication() != null) {
            chain.doFilter(request, response);
            return;
        }

        String token = header.substring(7).trim();
        try {
            Claims claims = jwtService.parseAndVerify(token);
            String rawEmail = claims.get("email", String.class);
            final String email = (rawEmail != null) ? rawEmail : claims.getSubject();
            String rawSub = claims.get("cognito_sub", String.class);
            final String sub = (rawSub != null) ? rawSub : claims.getSubject();
            boolean emailVerified = !Boolean.FALSE.equals(claims.get("email_verified", Boolean.class));
            Number tokenVersionClaim = claims.get("token_version", Number.class);

            Optional<User> dbUser = (sub != null ? users.findByCognitoSub(sub) : Optional.<User>empty())
                    .or(() -> email != null ? users.findByEmail(User.normalizeEmail(email)) : Optional.empty());

            if (dbUser.isPresent()) {
                User user = dbUser.get();
                if (!user.isActive()) {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    return;
                }
                if (tokenVersionClaim != null && tokenVersionClaim.longValue() != user.tokenVersion()) {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    return;
                }
                var principal = new AuthenticatedUserPrincipal(
                        sub, user.email(), emailVerified, user.role().name(), user.tokenVersion(), true
                );
                var auth = new UsernamePasswordAuthenticationToken(
                        principal, token, List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name()))
                );
                SecurityContextHolder.getContext().setAuthentication(auth);
            } else {
                var principal = new AuthenticatedUserPrincipal(
                        sub, email, emailVerified, "UNSYNCED_CLIENT", 0L, false
                );
                var auth = new UsernamePasswordAuthenticationToken(
                        principal, token, List.of(new SimpleGrantedAuthority("ROLE_UNSYNCED_CLIENT"))
                );
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        } catch (Exception ex) {
            SecurityContextHolder.clearContext();
        }

        chain.doFilter(request, response);
    }
}