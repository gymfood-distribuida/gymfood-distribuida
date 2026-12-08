package com.gymfood.auth.infrastructure.adapter.out.persistence;

import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;

import java.util.Optional;

/**
 * Adapter: traduce el puerto {@link UserRepositoryPort} a Spring Data JPA y PostgreSQL.
 */
public class UserPersistenceAdapter implements UserRepositoryPort {

    private final UserJpaRepository repository;

    public UserPersistenceAdapter(UserJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean existsByEmail(String email) {
        return repository.existsByEmail(email);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return repository.findByEmail(email).map(this::toDomain);
    }

    @Override
    public User save(User user) {
        UserEntity entity = new UserEntity();
        entity.setId(user.id());
        entity.setFullName(user.fullName());
        entity.setEmail(user.email());
        entity.setPassword(user.password());
        entity.setRole(user.role().name());
        UserEntity saved = repository.save(entity);
        return user.withId(saved.getId());
    }

    private User toDomain(UserEntity entity) {
        return User.rehydrate(
                entity.getId(),
                entity.getFullName(),
                entity.getEmail(),
                entity.getPassword(),
                entity.getRole()
        );
    }
}
