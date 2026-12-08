package com.gymfood.auth.application.service;

import com.gymfood.auth.domain.event.DomainEvent;
import com.gymfood.auth.domain.event.UserRegisteredEvent;
import com.gymfood.auth.domain.exception.EmailAlreadyRegisteredException;
import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.port.in.RegisterCommand;
import com.gymfood.auth.domain.port.out.EventDispatchStrategy;
import com.gymfood.auth.domain.port.out.PasswordEncoderPort;
import com.gymfood.auth.domain.port.out.TokenProviderPort;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegisterUserServiceTest {

    @Test
    void registerPersistsUserAndNotifiesEveryStrategy() {
        InMemoryUsers users = new InMemoryUsers();
        List<DomainEvent> received = new ArrayList<>();
        RegisterUserService service = new RegisterUserService(
                users,
                new PrefixEncoder(),
                (email, role) -> "token-" + role,
                List.of(new RecordingStrategy(received), new RecordingStrategy(received))
        );

        var result = service.register(new RegisterCommand("Ana Perez", "ana@gymfood.com", "secreto123", "JEFE"));

        assertEquals("ana@gymfood.com", result.email());
        assertEquals("JEFE", result.role());
        assertEquals("token-JEFE", result.token());
        assertEquals("hash:secreto123", users.findByEmail("ana@gymfood.com").orElseThrow().password());
        assertEquals(2, received.size());
        assertTrue(received.get(0) instanceof UserRegisteredEvent);
    }

    @Test
    void duplicateEmailIsRejected() {
        InMemoryUsers users = new InMemoryUsers();
        RegisterUserService service = new RegisterUserService(
                users, new PrefixEncoder(), (email, role) -> "t", List.of()
        );
        service.register(new RegisterCommand("Ana", "ana@gymfood.com", "secreto123", "CLIENTE"));
        assertThrows(EmailAlreadyRegisteredException.class, () ->
                service.register(new RegisterCommand("Ana", "ana@gymfood.com", "secreto123", "CLIENTE")));
    }

    @Test
    void blankRoleDefaultsToCliente() {
        var user = User.createNew("Ana", "ana@gymfood.com", "hash", "  ");
        assertEquals("CLIENTE", user.role().name());
    }

    private static final class PrefixEncoder implements PasswordEncoderPort {
        @Override public String encode(String rawPassword) { return "hash:" + rawPassword; }
        @Override public boolean matches(String rawPassword, String encodedPassword) {
            return encodedPassword.equals("hash:" + rawPassword);
        }
    }

    private static final class RecordingStrategy implements EventDispatchStrategy {
        private final List<DomainEvent> received;
        private RecordingStrategy(List<DomainEvent> received) { this.received = received; }
        @Override public boolean supports(DomainEvent event) { return true; }
        @Override public void dispatch(DomainEvent event) { received.add(event); }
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
