package com.gymfood.catalogo.infrastructure.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuración de Spring Security OAuth2 Resource Server (Cognito JWT) + clave interna.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CognitoJwtAuthenticationConverter jwtAuthenticationConverter;
    private final InternalServiceKeyFilter internalServiceKeyFilter;

    public SecurityConfig(
            CognitoJwtAuthenticationConverter jwtAuthenticationConverter,
            InternalServiceKeyFilter internalServiceKeyFilter
    ) {
        this.jwtAuthenticationConverter = jwtAuthenticationConverter;
        this.internalServiceKeyFilter = internalServiceKeyFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(internalServiceKeyFilter, UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/catalogo/productos", "/api/v1/catalogo/productos/*").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/catalogo/plantillas").hasAnyRole("ADMIN", "JEFE", "EMPLEADO")
                        .requestMatchers(HttpMethod.POST, "/api/v1/catalogo/productos").hasAnyRole("ADMIN", "JEFE", "EMPLEADO")
                        .requestMatchers(HttpMethod.POST, "/api/v1/catalogo/productos/*/imagen").hasAnyRole("ADMIN", "JEFE", "EMPLEADO")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/catalogo/productos/*/precio").hasAnyRole("ADMIN", "JEFE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/catalogo/validar-precio").hasAnyRole("ADMIN", "JEFE", "EMPLEADO", "CAJERO")
                        .requestMatchers("/api/internal/**").hasRole("INTERNAL_SERVICE")
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write("{\"error\":\"NO_AUTENTICADO\",\"mensaje\":\"Token JWT requerido o inválido.\"}");
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write("{\"error\":\"ACCESO_DENEGADO\",\"mensaje\":\"No posee permisos suficientes para esta operación.\"}");
                        })
                );

        return http.build();
    }

    @Bean
    @ConditionalOnMissingBean(JwtDecoder.class)
    public JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:}") String issuerUri
    ) {
        if (issuerUri != null && !issuerUri.isBlank()) {
            return JwtDecoders.fromIssuerLocation(issuerUri.trim());
        }
        return token -> {
            throw new BadJwtException("No se ha configurado issuer-uri de Cognito para validar tokens JWT.");
        };
    }
}
