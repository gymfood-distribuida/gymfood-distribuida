package com.gymfood.catalogo.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymfood.catalogo.domain.service.MarginPolicyService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de beans de dominio y utilidades compartidas.
 */
@Configuration
public class DomainConfig {

    @Bean
    public MarginPolicyService marginPolicyService() {
        return new MarginPolicyService();
    }

    @Bean
    @ConditionalOnMissingBean(ObjectMapper.class)
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}
