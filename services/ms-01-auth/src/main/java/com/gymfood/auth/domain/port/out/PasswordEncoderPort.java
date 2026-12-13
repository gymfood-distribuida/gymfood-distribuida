package com.gymfood.auth.domain.port.out;

/** Puerto de salida (DIP): el caso de uso no depende de BCrypt. */
public interface PasswordEncoderPort {
    String encode(String rawPassword);
    boolean matches(String rawPassword, String encodedPassword);
}
