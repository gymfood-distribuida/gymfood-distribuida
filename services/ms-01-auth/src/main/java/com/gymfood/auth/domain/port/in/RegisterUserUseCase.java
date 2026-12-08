package com.gymfood.auth.domain.port.in;

/**
 * Puerto de entrada (ISP): el controlador de registro depende solo de este contrato,
 * no del login ni de la infraestructura.
 */
public interface RegisterUserUseCase {
    AuthResult register(RegisterCommand command);
}
