package com.gymfood.auth.infrastructure.adapter.out.persistence;

import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.model.UserRole;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;

import java.util.List;
import java.util.Optional;

public class UserPersistenceAdapter implements UserRepositoryPort {

    private final UserJpaRepository repository;

    public UserPersistenceAdapter(UserJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean existsByEmail(String email) {
        return repository.existsByEmailIgnoreCase(email);
    }

    @Override
    public boolean existsByRole(UserRole role) {
        return repository.existsByRole(role.name());
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return repository.findByEmailIgnoreCase(email).map(this::toDomain);
    }

    @Override
    public Optional<User> findByCognitoSub(String cognitoSub) {
        return repository.findByCognitoSub(cognitoSub).map(this::toDomain);
    }

    @Override
    public List<User> findAll() {
        return repository.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public User save(User user) {
        UserEntity entity = user.id() != null
                ? repository.findById(user.id()).orElseGet(UserEntity::new)
                : new UserEntity();
        entity.setCognitoSub(user.cognitoSub());
        entity.setFullName(user.fullName());
        entity.setEmail(User.normalizeEmail(user.email()));
        entity.setPassword(user.password());
        entity.setRole(user.role().name());
        entity.setStatus(user.status().name());
        entity.setTokenVersion(user.tokenVersion());
        UserEntity saved = repository.save(entity);
        return toDomain(saved);
    }

    private User toDomain(UserEntity entity) {
        return User.rehydrateFull(
                entity.getId(),
                entity.getCognitoSub(),
                entity.getFullName(),
                entity.getEmail(),
                entity.getPassword(),
                entity.getRole(),
                entity.getStatus(),
                entity.getTokenVersion()
        );
    }
}