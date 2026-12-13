package com.gymfood.catalogo.infrastructure.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Convierte tokens JWT emitidos por AWS Cognito extrayendo roles desde cognito:groups y claims de rol.
 */
@Component
public class CognitoJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();

        extractClaimValues(jwt.getClaim("cognito:groups"), authorities);
        extractClaimValues(jwt.getClaim("roles"), authorities);
        extractClaimValues(jwt.getClaim("custom:role"), authorities);
        extractClaimValues(jwt.getClaim("role"), authorities);

        String principal = resolvePrincipalName(jwt);
        return new JwtAuthenticationToken(jwt, authorities, principal);
    }

    private void extractClaimValues(Object claimValue, Set<GrantedAuthority> authorities) {
        if (claimValue == null) {
            return;
        }
        if (claimValue instanceof Collection<?> collection) {
            for (Object item : collection) {
                if (item != null) {
                    addNormalizedRole(item.toString(), authorities);
                }
            }
        } else if (claimValue instanceof String str) {
            for (String token : str.split("[,\\s]+")) {
                if (!token.isBlank()) {
                    addNormalizedRole(token, authorities);
                }
            }
        }
    }

    private void addNormalizedRole(String rawRole, Set<GrantedAuthority> authorities) {
        String normalized = rawRole.trim().toUpperCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return;
        }
        if (normalized.startsWith("ROLE_")) {
            authorities.add(new SimpleGrantedAuthority(normalized));
        } else {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + normalized));
        }
    }

    private String resolvePrincipalName(Jwt jwt) {
        for (String claim : List.of("cognito:username", "email", "sub")) {
            String value = jwt.getClaimAsString(claim);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "anonymous";
    }
}
