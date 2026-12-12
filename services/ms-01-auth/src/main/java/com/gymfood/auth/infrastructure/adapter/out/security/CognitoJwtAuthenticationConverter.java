package com.gymfood.auth.infrastructure.adapter.out.security;

import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.port.out.AuditLogPort;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Optional;

public class CognitoJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepositoryPort users;
    private final AuditLogPort auditLog;

    public CognitoJwtAuthenticationConverter(UserRepositoryPort users, AuditLogPort auditLog) {
        this.users = users;
        this.auditLog = auditLog;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String sub = jwt.getSubject();
        String email = jwt.getClaimAsString("email");
        boolean emailVerified = Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"));
        List<String> cognitoGroups = jwt.getClaimAsStringList("cognito:groups");

        Optional<User> dbUser = (sub != null ? users.findByCognitoSub(sub) : Optional.<User>empty())
                .or(() -> email != null ? users.findByEmail(User.normalizeEmail(email)) : Optional.empty());

        if (dbUser.isPresent()) {
            User user = dbUser.get();
            if (!user.isActive()) {
                throw new DisabledException("La cuenta se encuentra desactivada");
            }
            if (cognitoGroups != null && !cognitoGroups.isEmpty() && !cognitoGroups.contains(user.role().name())) {
                auditLog.record(
                        "ROLE_DISCREPANCY_DETECTED",
                        user.email(),
                        user.email(),
                        null,
                        "Discrepancia Cognito=" + cognitoGroups + " vs PostgreSQL=" + user.role() + ". Prevalece PostgreSQL."
                );
            }
            var principal = new AuthenticatedUserPrincipal(
                    sub,
                    user.email(),
                    emailVerified,
                    user.role().name(),
                    user.tokenVersion(),
                    true
            );
            return new UsernamePasswordAuthenticationToken(
                    principal,
                    jwt,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name()))
            );
        }

        var unsyncedPrincipal = new AuthenticatedUserPrincipal(
                sub,
                email,
                emailVerified,
                "UNSYNCED_CLIENT",
                0L,
                false
        );
        return new UsernamePasswordAuthenticationToken(
                unsyncedPrincipal,
                jwt,
                List.of(new SimpleGrantedAuthority("ROLE_UNSYNCED_CLIENT"))
        );
    }
}