package com.gymfood.auth.application.service;

import com.gymfood.auth.domain.event.DomainEvent;
import com.gymfood.auth.domain.event.UserRegisteredEvent;
import com.gymfood.auth.domain.exception.EmailAlreadyRegisteredException;
import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.port.in.AuthResult;
import com.gymfood.auth.domain.port.in.RegisterCommand;
import com.gymfood.auth.domain.port.in.RegisterUserUseCase;
import com.gymfood.auth.domain.port.out.EventDispatchStrategy;
import com.gymfood.auth.domain.port.out.PasswordEncoderPort;
import com.gymfood.auth.domain.port.out.TokenProviderPort;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;

import java.util.List;

/**
 * Caso de uso de registro de usuarios.
 * <ul>
 *   <li>SOLID (SRP): su única responsabilidad es coordinar el alta de usuarios.</li>
 *   <li>SOLID (DIP): depende únicamente de puertos ({@link UserRepositoryPort}, {@link PasswordEncoderPort}, {@link TokenProviderPort}).</li>
 *   <li>Observer / Event Publisher + Strategy (SOLID: OCP): publica {@link UserRegisteredEvent} recorriendo las
 *       estrategias {@link EventDispatchStrategy} registradas, permitiendo agregar nuevos canales sin modificar esta clase.</li>
 * </ul>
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
        if (users.existsByEmail(command.email())) {
            throw new EmailAlreadyRegisteredException();
        }

        String hash = passwords.encode(command.password());
        User saved = users.save(User.createNew(command.fullName(), command.email(), hash, command.role()));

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
