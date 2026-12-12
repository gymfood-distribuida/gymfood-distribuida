package com.gymfood.auth.domain.port.in;

/** Puerto de entrada (ISP): contrato exclusivo del inicio de sesión. */
public interface LoginUserUseCase {
    AuthResult login(LoginCommand command);
}
