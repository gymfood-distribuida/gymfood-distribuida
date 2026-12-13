package com.gymfood.auth;

import com.gymfood.auth.application.service.InvitationSagaService;
import com.gymfood.auth.application.service.ProfileSyncAndRevocationService;
import com.gymfood.auth.application.service.RootAdminBootstrapService;
import com.gymfood.auth.domain.model.InvitationSagaState;
import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.model.UserRole;
import com.gymfood.auth.domain.port.out.AuditLogPort;
import com.gymfood.auth.domain.port.out.InvitationNotificationPort;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;
import com.gymfood.auth.infrastructure.adapter.out.identity.LocalIdentityAdapter;
import com.gymfood.auth.infrastructure.adapter.out.persistence.UserInvitationEntity;
import com.gymfood.auth.infrastructure.adapter.out.persistence.UserInvitationJpaRepository;
import com.gymfood.auth.infrastructure.adapter.out.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class HybridAuthSecurityIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepositoryPort users;

    @Autowired
    private UserInvitationJpaRepository invitations;

    @Autowired
    private InvitationSagaService invitationSaga;

    @Autowired
    private ProfileSyncAndRevocationService profileSync;

    @Autowired
    private RootAdminBootstrapService bootstrapService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private LocalIdentityAdapter localIdentity;

    @Autowired
    private AuditLogPort auditLog;

    @MockitoBean
    private InvitationNotificationPort notificationPort;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        invitations.deleteAll();
    }

    @Test
    void bootstrapAdminIsSingleAndRejectsSecondAdminOrAutoElevation() {
        User admin = users.findByEmail("admin@gymfood.local").orElseThrow();
        assertThat(admin.role()).isEqualTo(UserRole.ADMIN);

        // Idempotente si se vuelve a ejecutar con el mismo correo
        bootstrapService.bootstrapIfConfigured();

        // Aborta si se intenta configurar un segundo ADMIN distinto
        var secondAdminBootstrap = new RootAdminBootstrapService(
                users, localIdentity, auditLog, "otro-admin@gymfood.local"
        );
        assertThatThrownBy(secondAdminBootstrap::bootstrapIfConfigured)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ya existe otro propietario ADMIN");

        // Aborta y jamás auto-eleva una cuenta existente
        users.save(User.createExternal("sub-client-1", "Cliente Normal", "cliente@gymfood.local", UserRole.CLIENTE));
        var elevateAttempt = new RootAdminBootstrapService(
                users, localIdentity, auditLog, "cliente@gymfood.local"
        );
        assertThatThrownBy(elevateAttempt::bootstrapIfConfigured)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Prohibida auto-elevación");
    }

    @Test
    void invitationHierarchyAndConcurrencyAreEnforced() throws Exception {
        AtomicReference<String> capturedLink = new AtomicReference<>();
        doAnswer(inv -> {
            capturedLink.set(inv.getArgument(2));
            return null;
        }).when(notificationPort).sendInvitationLink(eq("jefe1@gymfood.local"), eq(UserRole.JEFE), any(), any());

        // ADMIN invita a JEFE
        UserInvitationEntity jefeInvite = invitationSaga.createInvitation(
                "admin@gymfood.local", "jefe1@gymfood.local", "JEFE"
        );
        assertThat(jefeInvite.getSagaState()).isEqualTo(InvitationSagaState.PENDING);

        String rawToken = capturedLink.get().substring(capturedLink.get().indexOf("#token=") + 7);

        // Concurrencia: dos hilos aceptan exactamente al mismo tiempo; solo 1 puede ganar el reclamo
        CountDownLatch startGate = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        List<Callable<Boolean>> tasks = List.of(
                () -> {
                    startGate.await();
                    try {
                        invitationSaga.acceptInvitation(rawToken, "jefe1@gymfood.local", "Jefe Uno", "ClaveFuerte1!");
                        return true;
                    } catch (Exception ex) {
                        return false;
                    }
                },
                () -> {
                    startGate.await();
                    try {
                        invitationSaga.acceptInvitation(rawToken, "jefe1@gymfood.local", "Jefe Uno", "ClaveFuerte1!");
                        return true;
                    } catch (Exception ex) {
                        return false;
                    }
                }
        );
        startGate.countDown();
        List<Future<Boolean>> results = pool.invokeAll(tasks);
        pool.shutdown();

        long successes = results.stream().filter(f -> {
            try { return f.get(); } catch (Exception e) { return false; }
        }).count();
        assertThat(successes).isEqualTo(1L);

        // JEFE puede invitar EMPLEADO, pero recibe 403 si intenta invitar otro JEFE
        assertThatThrownBy(() -> invitationSaga.createInvitation(
                "jefe1@gymfood.local", "otro-jefe@gymfood.local", "JEFE"
        )).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void compensationNeverDeletesPreexistingExternalAccount() {
        AtomicReference<String> capturedLink = new AtomicReference<>();
        doAnswer(inv -> {
            capturedLink.set(inv.getArgument(2));
            return null;
        }).when(notificationPort).sendInvitationLink(eq("ocupado@gymfood.local"), eq(UserRole.EMPLEADO), any(), any());

        UserInvitationEntity inv = invitationSaga.createInvitation(
                "admin@gymfood.local", "ocupado@gymfood.local", "EMPLEADO"
        );
        String rawToken = capturedLink.get().substring(capturedLink.get().indexOf("#token=") + 7);

        // Simulamos que el correo ya existía en Cognito antes de esta Saga
        localIdentity.registerPreexistingExternalAccount("ocupado@gymfood.local", "sub-preexistente-999", UserRole.CLIENTE);

        assertThatThrownBy(() -> invitationSaga.acceptInvitation(
                rawToken, "ocupado@gymfood.local", "Empleado Ocupado", "ClaveFuerte1!"
        )).isInstanceOf(IllegalStateException.class);

        UserInvitationEntity updated = invitations.findById(inv.getId()).orElseThrow();
        assertThat(updated.getSagaState()).isEqualTo(InvitationSagaState.COMPENSATION_REQUIRED);
        assertThat(updated.getCreatedCognitoSub()).isNull();
    }

    @Test
    void syncProfileForcesClienteRoleAndDeactivationRevokesJwtImmediately() throws Exception {
        // 1. Primer sync de CLIENTE con JWT válido
        String clientJwt = jwtService.generateToken("nuevo.cliente@gymfood.local", "UNSYNCED_CLIENT", 1L, "sub-cli-777");

        mockMvc.perform(post("/api/auth/sync-profile")
                        .header("Authorization", "Bearer " + clientJwt)
                        .contentType("application/json")
                        .content("{\"fullName\":\"Cliente Nuevo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("CLIENTE"));

        // 2. Desactivación por ADMIN invalida al instante el JWT aún vigente por firma/expiración
        String syncedClientJwt = jwtService.generateToken("nuevo.cliente@gymfood.local", "CLIENTE", 1L, "sub-cli-777");
        String adminJwt = jwtService.generateToken("admin@gymfood.local", "ADMIN", 1L,
                users.findByEmail("admin@gymfood.local").orElseThrow().cognitoSub());

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + syncedClientJwt))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/admin/users/nuevo.cliente@gymfood.local/deactivate")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"))
                .andExpect(jsonPath("$.tokenVersion").value(2));

        // El mismo JWT anterior ahora devuelve 401 tanto en /api/auth/me como en el endpoint interno
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + syncedClientJwt))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/internal/sessions/validate")
                        .param("sub", "sub-cli-777")
                        .header("X-Internal-Service-Key", "test-internal-service-key-2026"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void publicRegisterRejectsPrivilegedRoles() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content("""
                                {
                                  "fullName": "Intruso Admin",
                                  "email": "intruso@gymfood.local",
                                  "password": "ClaveFuerte1!",
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
}