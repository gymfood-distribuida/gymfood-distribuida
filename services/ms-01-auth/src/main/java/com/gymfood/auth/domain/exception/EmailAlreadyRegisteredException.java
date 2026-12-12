package com.gymfood.auth.domain.exception;

public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException() {
        super("El correo ya está registrado");
    }

    public EmailAlreadyRegisteredException(String message) {
        super(message);
    }
}