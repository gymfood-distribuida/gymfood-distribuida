package com.gymfood.auth.domain.port.out;

/** Puerto de salida (DIP): el caso de uso no depende de la librería JWT. */
public interface TokenProviderPort {
    String generate(String email, String role);
}
