package com.gymfood.catalogo.infrastructure.security;

import com.gymfood.catalogo.domain.model.RolUsuario;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Utilidad para mapear las autoridades de Spring Security a roles de dominio.
 */
public final class SecurityContextRoleExtractor {

    private SecurityContextRoleExtractor() {
    }

    public static Set<RolUsuario> extractCurrentRoles() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return EnumSet.noneOf(RolUsuario.class);
        }

        Set<RolUsuario> roles = EnumSet.noneOf(RolUsuario.class);
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String name = authority.getAuthority();
            if (name == null) {
                continue;
            }
            String clean = name.startsWith("ROLE_") ? name.substring(5) : name;
            try {
                roles.add(RolUsuario.valueOf(clean.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
                // Ignora autoridades técnicas que no corresponden a un RolUsuario del catálogo.
            }
        }
        return roles;
    }
}
