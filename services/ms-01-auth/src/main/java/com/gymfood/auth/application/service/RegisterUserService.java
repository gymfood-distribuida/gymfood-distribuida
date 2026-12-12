package com.gymfood.auth.application.service;

import com.gymfood.auth.domain.event.DomainEvent;
import com.gymfood.auth.domain.event.UserRegisteredEvent;
import com.gymfood.auth.domain.exception.EmailAlreadyRegisteredException;
import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.model.UserRole;
import com.gymfood.auth.domain.port.in.AuthResult;
import com.gymfood.auth.domain.port.in.RegisterCommand;
import com.gymfood.auth.domain.port.in.RegisterUserUseCase;
import com.gymfood.auth.domain.port.out.EventDispatchStrategy;
import com.gymfood.auth.domain.port.out.PasswordEncoderPort;
import com.gymfood.auth.domain.port.out.TokenProviderPort;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;

import java.util.List;

/**
 * Caso de uso de registro público. Solo admite el rol CLIENTE;
 * los roles privilegiados (JEFE, EMPLEADO) se aprovisionan mediante invitación firmada.
 */
public final class RegisterUserService implements RegisterUserUseCase {

    private final UserRepositoryPort users;
    private final PasswordEncoderPort passwords;
    private final TokenProviderPort tokens;
    private final List<EventDispatchStrategy> strategies;

    public RegisterUserService(
            UserRepositoryPort users,
            PasswordEncoderPort passwords,
            TokenProviderPort tokens,
            List<EventDispatchStrategy> strategies
    ) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.strategies = List.copyOf(strategies);
    }

    @Override
    public AuthResult register(RegisterCommand command) {
        UserRole requestedRole = UserRole.from(command.role());
        if (requestedRole != UserRole.CLIENTE) {
            throw new IllegalArgumentException("El registro público solo permite el rol CLIENTE");
        }

        String normalizedEmail = User.normalizeEmail(command.email());
        if (users.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyRegisteredException("El correo ya está registrado");
        }

        String hash = passwords.encode(command.password());
        User saved = users.save(User.createNew(command.fullName(), normalizedEmail, hash, UserRole.CLIENTE.name()));

        UserRegisteredEvent event = new UserRegisteredEvent(
                saved.email(),
                saved.fullName(),
                saved.role().name()
        );
        publish(event);

        String token = tokens.generate(saved.email(), saved.role().name());
        return new AuthResult(token, saved.email(), saved.fullName(), saved.role().name());
    }

    private void publish(DomainEvent event) {
        for (EventDispatchStrategy strategy : strategies) {
            if (strategy.supports(event)) {
                strategy.dispatch(event);
            }
        }
    }
}