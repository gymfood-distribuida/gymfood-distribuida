package com.gymfood.auth.domain.port.out;

import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.model.UserRole;

import java.util.List;
import java.util.Optional;

public interface UserRepositoryPort {
    boolean existsByEmail(String email);
    Optional<User> findByEmail(String email);
    User save(User user);

    default boolean existsByRole(UserRole role) {
        return findAll().stream().anyMatch(u -> u.role() == role);
    }

    default Optional<User> findByCognitoSub(String cognitoSub) {
        if (cognitoSub == null) return Optional.empty();
        return findAll().stream()
                .filter(u -> cognitoSub.equals(u.cognitoSub()))
                .findFirst();
    }

    default List<User> findAll() {
        return List.of();
    }
}