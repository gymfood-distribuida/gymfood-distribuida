package com.gymfood.auth.application.service;

import com.gymfood.auth.domain.exception.InvalidCredentialsException;
import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.port.in.AuthResult;
import com.gymfood.auth.domain.port.in.LoginCommand;
import com.gymfood.auth.domain.port.in.LoginUserUseCase;
import com.gymfood.auth.domain.port.out.PasswordEncoderPort;
import com.gymfood.auth.domain.port.out.TokenProviderPort;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;

/**
 * Caso de uso de autenticación de usuarios.
 * <ul>
 *   <li>SOLID (SRP): solo valida credenciales y emite el token JWT.</li>
 *   <li>SOLID (DIP): interactúa con persistencia, hash y firma JWT únicamente a través de puertos de salida.</li>
 * </ul>
 */
public final class LoginUserService implements LoginUserUseCase {

    private final UserRepositoryPort users;
    private final PasswordEncoderPort passwords;
    private final TokenProviderPort tokens;

    public LoginUserService(UserRepositoryPort users, PasswordEncoderPort passwords, TokenProviderPort tokens) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    @Override
    public AuthResult login(LoginCommand command) {
        User user = users.findByEmail(command.email())
                .filter(found -> passwords.matches(command.password(), found.password()))
                .orElseThrow(InvalidCredentialsException::new);

        String token = tokens.generate(user.email(), user.role().name());
        return new AuthResult(token, user.email(), user.fullName(), user.role().name());
    }
}
