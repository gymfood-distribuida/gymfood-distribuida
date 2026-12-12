package com.gymfood.auth.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserJpaRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByEmailIgnoreCase(String email);
    Optional<UserEntity> findByCognitoSub(String cognitoSub);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByRole(String role);
}