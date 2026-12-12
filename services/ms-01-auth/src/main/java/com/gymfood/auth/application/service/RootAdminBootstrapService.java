package com.gymfood.auth.application.service;

import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.model.UserRole;
import com.gymfood.auth.domain.port.out.AuditLogPort;
import com.gymfood.auth.domain.port.out.IdentityProviderPort;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Aprovisiona exclusivamente al propietario único ADMIN verificando GYMFOOD_ROOT_ADMIN_EMAIL.
 * Nunca eleva cuentas existentes ni utiliza contraseñas predecibles.
 */
public class RootAdminBootstrapService {

    private static final Logger log = LoggerFactory.getLogger(RootAdminBootstrapService.class);

    private final UserRepositoryPort users;
    private final IdentityProviderPort identityProvider;
    private final AuditLogPort auditLog;
    private final String configuredRootAdminEmail;

    public RootAdminBootstrapService(
            UserRepositoryPort users,
            IdentityProviderPort identityProvider,
            AuditLogPort auditLog,
            String configuredRootAdminEmail
    ) {
        this.users = users;
        this.identityProvider = identityProvider;
        this.auditLog = auditLog;
        this.configuredRootAdminEmail = configuredRootAdminEmail;
    }

    @Transactional
    public void bootstrapIfConfigured() {
        if (configuredRootAdminEmail == null || configuredRootAdminEmail.isBlank()) {
            log.info("GYMFOOD_ROOT_ADMIN_EMAIL no configurado; se omite bootstrap de ADMIN.");
            return;
        }

        String rootEmail = User.normalizeEmail(configuredRootAdminEmail);
        Optional<User> existingByEmail = users.findByEmail(rootEmail);

        if (existingByEmail.isPresent()) {
            User existing = existingByEmail.get();
            if (existing.role() == UserRole.ADMIN) {
                log.info("ADMIN único ya inicializado para {}", rootEmail);
                return;
            }
            auditLog.record(
                    "ROOT_ADMIN_BOOTSTRAP_ABORTED",
                    "SYSTEM",
                    rootEmail,
                    null,
                    "Abortado: el correo ya pertenece a una cuenta existente con rol " + existing.role() + ". Prohibida auto-elevación."
            );
            throw new IllegalStateException(
                    "Abortando bootstrap ADMIN: el correo ya existe con rol " + existing.role() + ". Prohibida auto-elevación."
            );
        }

        if (users.existsByRole(UserRole.ADMIN)) {
            auditLog.record(
                    "ROOT_ADMIN_BOOTSTRAP_ABORTED",
                    "SYSTEM",
                    rootEmail,
                    null,
                    "Abortado: ya existe un usuario con rol ADMIN en PostgreSQL."
            );
            throw new IllegalStateException("Abortando bootstrap ADMIN: ya existe otro propietario ADMIN registrado.");
        }

        String adminDisplayName = "Administrador GymFood";
        String cognitoSub = identityProvider.ensureRootAdminIdentity(rootEmail, adminDisplayName);

        User adminUser = User.createExternal(cognitoSub, adminDisplayName, rootEmail, UserRole.ADMIN);
        users.save(adminUser);

        auditLog.record(
                "ROOT_ADMIN_BOOTSTRAPPED",
                "SYSTEM",
                rootEmail,
                null,
                "ADMIN único creado con cognitoSub=" + cognitoSub + ". Requiere cambio de clave inicial y MFA TOTP."
        );
        log.info("ADMIN único inicializado correctamente para {} (sub={})", rootEmail, cognitoSub);
    }
}