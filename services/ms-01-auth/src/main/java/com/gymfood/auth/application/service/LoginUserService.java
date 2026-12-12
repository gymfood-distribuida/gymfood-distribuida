package com.gymfood.auth.application.service;

import com.gymfood.auth.domain.exception.InvalidCredentialsException;
import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.port.in.AuthResult;
import com.gymfood.auth.domain.port.in.LoginCommand;
import com.gymfood.auth.domain.port.in.LoginUserUseCase;
import com.gymfood.auth.domain.port.out.PasswordEncoderPort;
import com.gymfood.auth.domain.port.out.TokenProviderPort;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;

public class LoginUserService implements LoginUserUseCase {

    private final UserRepositoryPort users;
    private final PasswordEncoderPort passwords;
    private final TokenProviderPort tokens;

    public LoginUserService(
            UserRepositoryPort users,
            PasswordEncoderPort passwords,
            TokenProviderPort tokens
    ) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    @Override
    public AuthResult login(LoginCommand command) {
        User user = users.findByEmail(User.normalizeEmail(command.email()))
                .orElseThrow(() -> new InvalidCredentialsException("Credenciales inválidas"));

        if (!user.isActive()) {
            throw new InvalidCredentialsException("La cuenta se encuentra desactivada");
        }

        if (User.EXTERNAL_IDENTITY_PASSWORD_MARKER.equals(user.password())
                || !passwords.matches(command.password(), user.password())) {
            throw new InvalidCredentialsException("Credenciales inválidas");
        }

        String token = tokens.generate(user.email(), user.role().name());
        return new AuthResult(token, user.email(), user.fullName(), user.role().name());
    }
}