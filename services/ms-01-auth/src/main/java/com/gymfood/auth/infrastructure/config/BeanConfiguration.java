package com.gymfood.auth.infrastructure.config;

import com.gymfood.auth.application.service.LoginUserService;
import com.gymfood.auth.application.service.RegisterUserService;
import com.gymfood.auth.domain.port.in.LoginUserUseCase;
import com.gymfood.auth.domain.port.in.RegisterUserUseCase;
import com.gymfood.auth.domain.port.out.EventDispatchStrategy;
import com.gymfood.auth.domain.port.out.NotificationPort;
import com.gymfood.auth.domain.port.out.PasswordEncoderPort;
import com.gymfood.auth.domain.port.out.TokenProviderPort;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;
import com.gymfood.auth.infrastructure.adapter.out.event.NotificationHttpAdapter;
import com.gymfood.auth.infrastructure.adapter.out.event.WelcomeEventDispatchStrategy;
import com.gymfood.auth.infrastructure.adapter.out.persistence.UserJpaRepository;
import com.gymfood.auth.infrastructure.adapter.out.persistence.UserPersistenceAdapter;
import com.gymfood.auth.infrastructure.adapter.out.security.BcryptPasswordAdapter;
import com.gymfood.auth.infrastructure.adapter.out.security.JwtService;
import com.gymfood.auth.infrastructure.adapter.out.security.JwtTokenAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Único punto de cableado Spring: conecta puertos de dominio con adaptadores.
 * Los casos de uso reciben interfaces, nunca clases de infraestructura (DIP).
 */
@Configuration
public class BeanConfiguration {

    @Bean
    public JwtService jwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration}") long expiration
    ) {
        return new JwtService(secret, expiration);
    }

    @Bean
    public TokenProviderPort tokenProviderPort(JwtService jwtService) {
        return new JwtTokenAdapter(jwtService);
    }

    @Bean
    public PasswordEncoderPort passwordEncoderPort(PasswordEncoder passwordEncoder) {
        return new BcryptPasswordAdapter(passwordEncoder);
    }

    @Bean
    public UserRepositoryPort userRepositoryPort(UserJpaRepository repository) {
        return new UserPersistenceAdapter(repository);
    }

    @Bean
    public NotificationPort notificationPort(
            RestClient.Builder restClientBuilder,
            @Value("${notifications.service.url}") String notificationsUrl
    ) {
        return new NotificationHttpAdapter(restClientBuilder, notificationsUrl);
    }

    @Bean
    public EventDispatchStrategy welcomeEventDispatchStrategy(NotificationPort notificationPort) {
        return new WelcomeEventDispatchStrategy(notificationPort);
    }

    @Bean
    public RegisterUserUseCase registerUserUseCase(
            UserRepositoryPort users,
            PasswordEncoderPort passwords,
            TokenProviderPort tokens,
            List<EventDispatchStrategy> strategies
    ) {
        return new RegisterUserService(users, passwords, tokens, strategies);
    }

    @Bean
    public LoginUserUseCase loginUserUseCase(
            UserRepositoryPort users,
            PasswordEncoderPort passwords,
            TokenProviderPort tokens
    ) {
        return new LoginUserService(users, passwords, tokens);
    }
}
