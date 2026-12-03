package com.gymfood.auth.domain.port.out;

import com.gymfood.auth.domain.model.User;

import java.util.Optional;

/** Puerto de salida (DIP): el dominio no conoce JPA ni PostgreSQL. */
public interface UserRepositoryPort {
    boolean existsByEmail(String email);
    Optional<User> findByEmail(String email);
    User save(User user);
}
