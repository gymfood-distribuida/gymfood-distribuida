package com.gymfood.inventario.infrastructure.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Extrae roles desde los claims de AWS Cognito (cognito:groups, custom:role, role)
 * y los normaliza al formato ROLE_<ROL> esperado por Spring Security.
 */
public class CognitoJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();

        agregarRolesDeClaimLista(jwt.getClaimAsStringList("cognito:groups"), authorities);
        agregarRolesDeClaimLista(jwt.getClaimAsStringList("roles"), authorities);
        agregarRolSimple(jwt.getClaimAsString("custom:role"), authorities);
        agregarRolSimple(jwt.getClaimAsString("role"), authorities);

        String principalName = jwt.getClaimAsString("email");
        if (principalName == null || principalName.isBlank()) {
            principalName = jwt.getSubject();
        }

        return new JwtAuthenticationToken(jwt, authorities, principalName);
    }

    private void agregarRolesDeClaimLista(List<String> rawRoles, Set<GrantedAuthority> authorities) {
        if (rawRoles == null) {
            return;
        }
        for (String role : rawRoles) {
            agregarRolSimple(role, authorities);
        }
    }

    private void agregarRolSimple(String rawRole, Collection<GrantedAuthority> authorities) {
        if (rawRole == null || rawRole.isBlank()) {
            return;
        }
        String normalizado = rawRole.trim().toUpperCase(Locale.ROOT);
        if (!normalizado.startsWith("ROLE_")) {
            normalizado = "ROLE_" + normalizado;
        }
        authorities.add(new SimpleGrantedAuthority(normalizado));
    }
}
