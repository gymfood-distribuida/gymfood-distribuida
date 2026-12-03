package com.gymfood.auth.application.service;

import com.gymfood.auth.domain.exception.InvalidCredentialsException;
import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.port.in.LoginCommand;
import com.gymfood.auth.domain.port.out.PasswordEncoderPort;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginUserServiceTest {

    @Test
    void loginReturnsTokenForValidCredentials() {
        InMemoryUsers users = new InMemoryUsers();
        users.save(User.createNew("Ana Perez", "ana@gymfood.com", "hash:secreto123", "CLIENTE"));

        LoginUserService service = new LoginUserService(
                users,
                new PrefixEncoder(),
                (email, role) -> "jwt-" + email + "-" + role
        );

        var result = service.login(new LoginCommand("ana@gymfood.com", "secreto123"));

        assertEquals("jwt-ana@gymfood.com-CLIENTE", result.token());
        assertEquals("ana@gymfood.com", result.email());
        assertEquals("Ana Perez", result.fullName());
        assertEquals("CLIENTE", result.role());
    }

    @Test
    void loginRejectsWrongPassword() {
        InMemoryUsers users = new InMemoryUsers();
        users.save(User.createNew("Ana Perez", "ana@gymfood.com", "hash:secreto123", "CLIENTE"));

        LoginUserService service = new LoginUserService(
                users,
                new PrefixEncoder(),
                (email, role) -> "jwt"
        );

        assertThrows(InvalidCredentialsException.class, () ->
                service.login(new LoginCommand("ana@gymfood.com", "incorrecta")));
    }

    @Test
    void loginRejectsUnknownEmail() {
        LoginUserService service = new LoginUserService(
                new InMemoryUsers(),
                new PrefixEncoder(),
                (email, role) -> "jwt"
        );

        assertThrows(InvalidCredentialsException.class, () ->
                service.login(new LoginCommand("nadie@gymfood.com", "secreto123")));
    }

    private static final class PrefixEncoder implements PasswordEncoderPort {
        @Override public String encode(String rawPassword) { return "hash:" + rawPassword; }
        @Override public boolean matches(String rawPassword, String encodedPassword) {
            return encodedPassword.equals("hash:" + rawPassword);
        }
    }

    private static final class InMemoryUsers implements UserRepositoryPort {
        private final ConcurrentHashMap<String, User> rows = new ConcurrentHashMap<>();
        @Override public boolean existsByEmail(String email) { return rows.containsKey(email); }
        @Override public Optional<User> findByEmail(String email) { return Optional.ofNullable(rows.get(email)); }
        @Override public User save(User user) {
            User stored = user.withId(rows.size() + 1L);
            rows.put(stored.email(), stored);
            return stored;
        }
    }
}
