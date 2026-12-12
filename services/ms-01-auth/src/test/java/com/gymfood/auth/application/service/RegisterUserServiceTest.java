package com.gymfood.auth.application.service;

import com.gymfood.auth.domain.event.DomainEvent;
import com.gymfood.auth.domain.exception.EmailAlreadyRegisteredException;
import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.port.in.AuthResult;
import com.gymfood.auth.domain.port.in.RegisterCommand;
import com.gymfood.auth.domain.port.out.EventDispatchStrategy;
import com.gymfood.auth.domain.port.out.PasswordEncoderPort;
import com.gymfood.auth.domain.port.out.TokenProviderPort;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegisterUserServiceTest {

    @Test
    void registerPersistsClienteAndNotifiesEveryStrategy() {
        InMemoryUsers users = new InMemoryUsers();
        List<DomainEvent> dispatched = new ArrayList<>();
        EventDispatchStrategy spyStrategy = new EventDispatchStrategy() {
            @Override
            public boolean supports(DomainEvent event) {
                return true;
            }

            @Override
            public void dispatch(DomainEvent event) {
                dispatched.add(event);
            }
        };

        RegisterUserService service = new RegisterUserService(
                users,
                new FakeEncoder(),
                (email, role) -> "jwt-" + email + "-" + role,
                List.of(spyStrategy)
        );

        AuthResult result = service.register(new RegisterCommand(
                "Cliente Gym",
                "cliente@gymfood.com",
                "ClaveFuerte1!",
                "CLIENTE"
        ));

        assertThat(result.role()).isEqualTo("CLIENTE");
        assertThat(result.email()).isEqualTo("cliente@gymfood.com");
        assertThat(result.token()).isEqualTo("jwt-cliente@gymfood.com-CLIENTE");
        assertThat(users.existsByEmail("cliente@gymfood.com")).isTrue();
        assertThat(dispatched).hasSize(1);
    }

    @Test
    void registerRejectsDuplicateEmail() {
        InMemoryUsers users = new InMemoryUsers();
        RegisterUserService service = new RegisterUserService(
                users,
                new FakeEncoder(),
                (email, role) -> "token",
                List.of()
        );

        service.register(new RegisterCommand("Cliente Uno", "dup@gymfood.com", "ClaveFuerte1!", "CLIENTE"));

        assertThatThrownBy(() -> service.register(
                new RegisterCommand("Cliente Dos", "dup@gymfood.com", "ClaveFuerte1!", "CLIENTE")
        )).isInstanceOf(EmailAlreadyRegisteredException.class);
    }

    @Test
    void registerRejectsPrivilegedRoles() {
        InMemoryUsers users = new InMemoryUsers();
        RegisterUserService service = new RegisterUserService(
                users,
                new FakeEncoder(),
                (email, role) -> "token",
                List.of()
        );

        assertThatThrownBy(() -> service.register(
                new RegisterCommand("Jefe Intruso", "jefe@gymfood.com", "ClaveFuerte1!", "JEFE")
        )).isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("CLIENTE");

        assertThatThrownBy(() -> service.register(
                new RegisterCommand("Admin Intruso", "admin@gymfood.com", "ClaveFuerte1!", "ADMIN")
        )).isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("CLIENTE");
    }

    private static final class InMemoryUsers implements UserRepositoryPort {
        private final Map<String, User> store = new HashMap<>();
        private long seq = 1L;

        @Override
        public boolean existsByEmail(String email) {
            return store.containsKey(User.normalizeEmail(email));
        }

        @Override
        public Optional<User> findByEmail(String email) {
            return Optional.ofNullable(store.get(User.normalizeEmail(email)));
        }

        @Override
        public User save(User user) {
            User saved = user.id() == null ? user.withId(seq++) : user;
            store.put(User.normalizeEmail(saved.email()), saved);
            return saved;
        }

        @Override
        public List<User> findAll() {
            return new ArrayList<>(store.values());
        }
    }

    private static final class FakeEncoder implements PasswordEncoderPort {
        @Override
        public String encode(String rawPassword) {
            return "{encoded}" + rawPassword;
        }

        @Override
        public boolean matches(String rawPassword, String encodedPassword) {
            return encodedPassword.equals("{encoded}" + rawPassword);
        }
    }
}