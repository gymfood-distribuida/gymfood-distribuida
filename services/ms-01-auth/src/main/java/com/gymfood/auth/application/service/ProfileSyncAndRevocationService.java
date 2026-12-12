package com.gymfood.auth.application.service;

import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.model.UserRole;
import com.gymfood.auth.domain.port.out.AuditLogPort;
import com.gymfood.auth.domain.port.out.IdentityProviderPort;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public class ProfileSyncAndRevocationService {

    private final UserRepositoryPort users;
    private final IdentityProviderPort identityProvider;
    private final AuditLogPort auditLog;

    public ProfileSyncAndRevocationService(
            UserRepositoryPort users,
            IdentityProviderPort identityProvider,
            AuditLogPort auditLog
    ) {
        this.users = users;
        this.identityProvider = identityProvider;
        this.auditLog = auditLog;
    }

    /**
     * Sincroniza un CLIENTE autenticado con JWT verificado de Cognito:
     * 1. sub y email provienen exclusivamente del token verificado.
     * 2. Exige correo verificado.
     * 3. Impide vincular un sub a un perfil ajeno existente.
     * 4. Asigna siempre el rol CLIENTE.
     */
    @Transactional
    public User syncClientProfile(String verifiedSub, String verifiedEmail, boolean emailVerified, String requestedName) {
        if (verifiedSub == null || verifiedSub.isBlank()) {
            throw new AccessDeniedException("Token sin identificador sub válido");
        }
        if (verifiedEmail == null || verifiedEmail.isBlank()) {
            throw new AccessDeniedException("Token sin correo electrónico válido");
        }
        if (!emailVerified) {
            throw new AccessDeniedException("Debes verificar tu correo electrónico antes de sincronizar el perfil");
        }

        String normalizedEmail = User.normalizeEmail(verifiedEmail);

        Optional<User> existingBySub = users.findByCognitoSub(verifiedSub);
        if (existingBySub.isPresent()) {
            User existing = existingBySub.get();
            if (!existing.isActive()) {
                throw new AccessDeniedException("Tu cuenta está desactivada");
            }
            return existing;
        }

        Optional<User> existingByEmail = users.findByEmail(normalizedEmail);
        if (existingByEmail.isPresent()) {
            auditLog.record("PROFILE_SYNC_REJECTED", normalizedEmail, normalizedEmail, null,
                    "Intento de vincular sub=" + verifiedSub + " a un perfil preexistente");
            throw new AccessDeniedException("No se puede vincular este identificador a un perfil ya existente");
        }

        String displayName = (requestedName != null && !requestedName.isBlank())
                ? requestedName.trim()
                : normalizedEmail.substring(0, normalizedEmail.indexOf('@'));

        User newClient = User.createExternal(verifiedSub, displayName, normalizedEmail, UserRole.CLIENTE);
        User saved = users.save(newClient);

        identityProvider.ensureUserInGroup(normalizedEmail, UserRole.CLIENTE);
        auditLog.record("CLIENT_PROFILE_SYNCED", normalizedEmail, normalizedEmail, null,
                "Perfil CLIENTE creado con sub=" + verifiedSub);

        return saved;
    }

    @Transactional
    public User deactivateUser(String rawTargetEmail, String actorEmail) {
        User actor = users.findByEmail(User.normalizeEmail(actorEmail))
                .filter(User::isActive)
                .orElseThrow(() -> new AccessDeniedException("Usuario emisor no activo o no encontrado"));

        String targetEmail = User.normalizeEmail(rawTargetEmail);
        User target = users.findByEmail(targetEmail)
                .orElseThrow(() -> new IllegalArgumentException("Usuario objetivo no encontrado"));

        if (target.role() == UserRole.ADMIN) {
            throw new AccessDeniedException("No se puede desactivar al propietario único ADMIN");
        }
        if (actor.role() == UserRole.JEFE && (target.role() == UserRole.JEFE || target.role() == UserRole.ADMIN)) {
            throw new AccessDeniedException("Un JEFE no puede desactivar a otro JEFE ni al ADMIN");
        }
        if (actor.role() != UserRole.ADMIN && actor.role() != UserRole.JEFE) {
            throw new AccessDeniedException("No tienes permisos para desactivar cuentas");
        }

        identityProvider.disableAndSignOutUser(target.email());
        User deactivated = users.save(target.deactivate());

        auditLog.record("USER_DEACTIVATED", actor.email(), target.email(), null,
                "Cuenta desactivada y tokenVersion incrementado a " + deactivated.tokenVersion());
        return deactivated;
    }

    @Transactional(readOnly = true)
    public List<User> listAllUsers() {
        return users.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<User> findActiveBySubjectOrEmail(String subject, String email) {
        if (subject != null && !subject.isBlank()) {
            Optional<User> bySub = users.findByCognitoSub(subject);
            if (bySub.isPresent()) {
                return bySub.filter(User::isActive);
            }
        }
        if (email != null && !email.isBlank()) {
            return users.findByEmail(User.normalizeEmail(email)).filter(User::isActive);
        }
        return Optional.empty();
    }
}