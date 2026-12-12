package com.gymfood.auth.application.service;

import com.gymfood.auth.domain.exception.EmailAlreadyRegisteredException;
import com.gymfood.auth.domain.model.InvitationSagaState;
import com.gymfood.auth.domain.model.ProvisionedIdentity;
import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.model.UserRole;
import com.gymfood.auth.domain.port.out.AuditLogPort;
import com.gymfood.auth.domain.port.out.IdentityProviderPort;
import com.gymfood.auth.domain.port.out.InvitationNotificationPort;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;
import com.gymfood.auth.infrastructure.adapter.out.persistence.UserInvitationEntity;
import com.gymfood.auth.infrastructure.adapter.out.persistence.UserInvitationJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

public class InvitationSagaService {

    private static final Logger log = LoggerFactory.getLogger(InvitationSagaService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Pattern STRONG_PASSWORD_PATTERN =
            Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,128}$");

    private final UserInvitationJpaRepository invitations;
    private final UserRepositoryPort users;
    private final IdentityProviderPort identityProvider;
    private final InvitationNotificationPort notificationPort;
    private final AuditLogPort auditLog;
    private final InvitationSagaTxHelper txHelper;
    private final String frontendInviteBaseUrl;
    private final long jefeTtlHours;
    private final long empleadoTtlHours;
    private final long processingTimeoutSeconds;
    private final int maxAttempts;

    public InvitationSagaService(
            UserInvitationJpaRepository invitations,
            UserRepositoryPort users,
            IdentityProviderPort identityProvider,
            InvitationNotificationPort notificationPort,
            AuditLogPort auditLog,
            InvitationSagaTxHelper txHelper,
            String frontendInviteBaseUrl,
            long jefeTtlHours,
            long empleadoTtlHours,
            long processingTimeoutSeconds,
            int maxAttempts
    ) {
        this.invitations = invitations;
        this.users = users;
        this.identityProvider = identityProvider;
        this.notificationPort = notificationPort;
        this.auditLog = auditLog;
        this.txHelper = txHelper;
        this.frontendInviteBaseUrl = frontendInviteBaseUrl;
        this.jefeTtlHours = jefeTtlHours;
        this.empleadoTtlHours = empleadoTtlHours;
        this.processingTimeoutSeconds = processingTimeoutSeconds;
        this.maxAttempts = maxAttempts;
    }

    public UserInvitationEntity createInvitation(String actorEmail, String rawTargetEmail, String rawTargetRole) {
        User actor = users.findByEmail(User.normalizeEmail(actorEmail))
                .filter(User::isActive)
                .orElseThrow(() -> new AccessDeniedException("Usuario emisor no activo o no encontrado"));

        UserRole targetRole = UserRole.from(rawTargetRole);
        if (!actor.role().canInvite(targetRole)) {
            auditLog.record("INVITATION_DENIED", actor.email(), rawTargetEmail, null,
                    "Rol " + actor.role() + " no autorizado para invitar rol " + targetRole);
            throw new AccessDeniedException("No tienes permisos para invitar usuarios con rol " + targetRole);
        }

        String targetEmail = User.normalizeEmail(rawTargetEmail);
        if (targetEmail == null || !targetEmail.contains("@")) {
            throw new IllegalArgumentException("Correo de invitado inválido");
        }
        if (users.existsByEmail(targetEmail)) {
            throw new EmailAlreadyRegisteredException("El correo ya se encuentra registrado en GymFood");
        }

        String rawToken = generate256BitToken();
        String tokenHash = sha256Hex(rawToken);
        long ttlHours = (targetRole == UserRole.JEFE) ? jefeTtlHours : empleadoTtlHours;
        Instant expiresAt = Instant.now().plus(ttlHours, ChronoUnit.HOURS);

        UserInvitationEntity entity = new UserInvitationEntity();
        entity.setEmail(targetEmail);
        entity.setRole(targetRole.name());
        entity.setTokenHash(tokenHash);
        entity.setSagaState(InvitationSagaState.PENDING);
        entity.setInvitedByEmail(actor.email());
        entity.setExpiresAt(expiresAt);
        UserInvitationEntity saved = invitations.save(entity);

        String invitationLink = frontendInviteBaseUrl + "#token=" + rawToken;
        notificationPort.sendInvitationLink(targetEmail, targetRole, invitationLink, expiresAt);

        auditLog.record("INVITATION_CREATED", actor.email(), targetEmail, null,
                "Invitación creada con id=" + saved.getId() + " rol=" + targetRole);
        return saved;
    }

    public User acceptInvitation(String rawToken, String rawEmail, String fullName, String rawPassword) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("El token de invitación es obligatorio");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("El nombre completo es obligatorio");
        }
        if (rawPassword == null || !STRONG_PASSWORD_PATTERN.matcher(rawPassword).matches()) {
            throw new IllegalArgumentException("La contraseña debe tener mínimo 8 caracteres, mayúscula, minúscula, número y símbolo");
        }

        String normalizedEmail = User.normalizeEmail(rawEmail);
        if (normalizedEmail == null || !normalizedEmail.contains("@")) {
            throw new IllegalArgumentException("Correo electrónico inválido");
        }

        txHelper.recoverStaleProcessing(
                Instant.now().minusSeconds(processingTimeoutSeconds),
                Instant.now()
        );

        String tokenHash = sha256Hex(rawToken.trim());
        UserInvitationEntity invitation = invitations.findByTokenHash(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException("Invitación inválida o inexistente"));

        if (!invitation.getEmail().equalsIgnoreCase(normalizedEmail)) {
            throw new IllegalArgumentException("El correo no coincide con la invitación emitida");
        }
        if (invitation.getRevokedAt() != null) {
            throw new IllegalStateException("La invitación fue revocada");
        }
        if (invitation.getExpiresAt().isBefore(Instant.now())) {
            throw new IllegalStateException("La invitación ha expirado");
        }
        if (invitation.getSagaState() != InvitationSagaState.PENDING) {
            throw new IllegalStateException("La invitación no está disponible para aceptación (estado=" + invitation.getSagaState() + ")");
        }

        String operationId = UUID.randomUUID().toString();
        boolean claimed = txHelper.claimInvitation(invitation.getId(), operationId, Instant.now(), maxAttempts);
        if (!claimed) {
            throw new IllegalStateException("La invitación ya está siendo procesada o alcanzó el límite de intentos");
        }

        UserRole targetRole = UserRole.from(invitation.getRole());
        ProvisionedIdentity provisioned = null;

        try {
            provisioned = identityProvider.provisionInvitedUser(
                    operationId,
                    normalizedEmail,
                    fullName.trim(),
                    rawPassword,
                    targetRole,
                    invitation.getCreatedCognitoSub()
            );

            if (provisioned.createdByThisOperation()) {
                txHelper.recordProvisionedSub(invitation.getId(), provisioned.cognitoSub());
            }

            User createdUser = txHelper.completeSagaAndPersistUser(
                    invitation.getId(),
                    provisioned.cognitoSub(),
                    fullName.trim(),
                    normalizedEmail,
                    targetRole
            );

            auditLog.record("INVITATION_ACCEPTED", normalizedEmail, normalizedEmail, operationId,
                    "Usuario aprovisionado con rol=" + targetRole + " sub=" + provisioned.cognitoSub());
            return createdUser;

        } catch (Exception ex) {
            log.error("Fallo en Saga de invitación id={} operationId={}: {}", invitation.getId(), operationId, ex.getMessage());

            if (provisioned != null && provisioned.createdByThisOperation() && provisioned.cognitoSub() != null) {
                try {
                    identityProvider.compensateProvisionedUser(operationId, provisioned.cognitoSub(), normalizedEmail);
                    txHelper.finalizeCompensated(invitation.getId(), maxAttempts, ex.getMessage());
                    auditLog.record("INVITATION_SAGA_COMPENSATED", "SYSTEM", normalizedEmail, operationId,
                            "Identidad revertida tras fallo: " + ex.getMessage());
                } catch (Exception compEx) {
                    txHelper.markCompensationRequired(
                            invitation.getId(),
                            "Fallo principal: " + ex.getMessage() + " | Fallo compensación: " + compEx.getMessage()
                    );
                    auditLog.record("INVITATION_COMPENSATION_REQUIRED", "SYSTEM", normalizedEmail, operationId,
                            "CRÍTICO: falló compensación para sub=" + provisioned.cognitoSub() + ": " + compEx.getMessage());
                }
            } else {
                txHelper.markCompensationRequired(invitation.getId(), ex.getMessage());
                auditLog.record("INVITATION_COMPENSATION_REQUIRED", "SYSTEM", normalizedEmail, operationId,
                        "Revisión requerida antes de reintento: " + ex.getMessage());
            }
            throw new IllegalStateException("No se pudo completar el alta por invitación: " + ex.getMessage(), ex);
        }
    }

    public UserInvitationEntity compensateInvitation(Long invitationId, String actorEmail) {
        UserInvitationEntity invitation = invitations.findById(invitationId)
                .orElseThrow(() -> new IllegalArgumentException("Invitación no encontrada"));

        if (invitation.getSagaState() != InvitationSagaState.COMPENSATION_REQUIRED) {
            throw new IllegalStateException("Solo se puede compensar una invitación en estado COMPENSATION_REQUIRED");
        }

        if (invitation.getCreatedCognitoSub() != null && !invitation.getCreatedCognitoSub().isBlank()) {
            identityProvider.compensateProvisionedUser(
                    invitation.getOperationId(),
                    invitation.getCreatedCognitoSub(),
                    invitation.getEmail()
            );
        }

        txHelper.finalizeCompensated(invitation.getId(), maxAttempts, "Compensación confirmada por " + actorEmail);
        auditLog.record("INVITATION_COMPENSATION_CONFIRMED", actorEmail, invitation.getEmail(),
                invitation.getOperationId(), "Compensación ejecutada manualmente sobre invitación id=" + invitationId);

        return invitations.findById(invitationId).orElseThrow();
    }

    public UserInvitationEntity revokeInvitation(Long invitationId, String actorEmail) {
        User actor = users.findByEmail(User.normalizeEmail(actorEmail))
                .filter(User::isActive)
                .orElseThrow(() -> new AccessDeniedException("Usuario no autorizado"));

        UserInvitationEntity invitation = invitations.findById(invitationId)
                .orElseThrow(() -> new IllegalArgumentException("Invitación no encontrada"));

        UserRole targetRole = UserRole.from(invitation.getRole());
        if (!actor.role().canInvite(targetRole)) {
            throw new AccessDeniedException("No tienes permisos para revocar esta invitación");
        }
        if (invitation.getSagaState() != InvitationSagaState.PENDING) {
            throw new IllegalStateException("Solo se pueden revocar invitaciones en estado PENDING");
        }

        invitation.setRevokedAt(Instant.now());
        invitation.setSagaState(InvitationSagaState.FAILED);
        invitation.setLastError("Revocada por " + actor.email());
        UserInvitationEntity saved = invitations.save(invitation);

        auditLog.record("INVITATION_REVOKED", actor.email(), invitation.getEmail(), null,
                "Invitación id=" + invitationId + " revocada");
        return saved;
    }

    public List<UserInvitationEntity> listAll() {
        return invitations.findAllByOrderByCreatedAtDesc();
    }

    public static String sha256Hex(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    private String generate256BitToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}