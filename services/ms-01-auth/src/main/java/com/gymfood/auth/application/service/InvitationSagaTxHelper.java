package com.gymfood.auth.application.service;

import com.gymfood.auth.domain.model.InvitationSagaState;
import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.model.UserRole;
import com.gymfood.auth.domain.port.out.UserRepositoryPort;
import com.gymfood.auth.infrastructure.adapter.out.persistence.UserInvitationEntity;
import com.gymfood.auth.infrastructure.adapter.out.persistence.UserInvitationJpaRepository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Ejecuta transacciones locales cortas y aisladas en PostgreSQL para cada paso de la Saga,
 * evitando mantener bloqueos de BD abiertos mientras se llama a AWS Cognito.
 */
public class InvitationSagaTxHelper {

    private final UserInvitationJpaRepository invitations;
    private final UserRepositoryPort users;

    public InvitationSagaTxHelper(UserInvitationJpaRepository invitations, UserRepositoryPort users) {
        this.invitations = invitations;
        this.users = users;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean claimInvitation(Long invitationId, String operationId, Instant now, int maxAttempts) {
        int updated = invitations.claimForProcessing(
                invitationId,
                operationId,
                now,
                maxAttempts,
                InvitationSagaState.PENDING,
                InvitationSagaState.PROCESSING
        );
        return updated == 1;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordProvisionedSub(Long invitationId, String cognitoSub) {
        invitations.findById(invitationId).ifPresent(inv -> {
            inv.setCreatedCognitoSub(cognitoSub);
            invitations.save(inv);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public User completeSagaAndPersistUser(
            Long invitationId,
            String cognitoSub,
            String fullName,
            String email,
            UserRole role
    ) {
        UserInvitationEntity inv = invitations.findById(invitationId)
                .orElseThrow(() -> new IllegalStateException("Invitación no encontrada al completar Saga"));

        if (inv.getSagaState() != InvitationSagaState.PROCESSING) {
            throw new IllegalStateException("Estado inválido de Saga al completar: " + inv.getSagaState());
        }

        Optional<User> existing = users.findByEmail(email);
        User persistedUser;
        if (existing.isPresent()) {
            User current = existing.get();
            if (current.cognitoSub() != null && !current.cognitoSub().equals(cognitoSub)) {
                throw new IllegalStateException("El correo ya está asociado a otro identificador Cognito");
            }
            persistedUser = users.save(current.withCognitoSub(cognitoSub));
        } else {
            persistedUser = users.save(User.createExternal(cognitoSub, fullName, email, role));
        }

        inv.setSagaState(InvitationSagaState.COMPLETED);
        inv.setUsedAt(Instant.now());
        inv.setLastError(null);
        invitations.save(inv);

        return persistedUser;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markCompensationRequired(Long invitationId, String errorMessage) {
        invitations.findById(invitationId).ifPresent(inv -> {
            inv.setSagaState(InvitationSagaState.COMPENSATION_REQUIRED);
            inv.setLastError(truncate(errorMessage));
            invitations.save(inv);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void finalizeCompensated(Long invitationId, int maxAttempts, String errorMessage) {
        invitations.findById(invitationId).ifPresent(inv -> {
            inv.setCreatedCognitoSub(null);
            inv.setOperationId(null);
            inv.setProcessingStartedAt(null);
            inv.setLastError(truncate(errorMessage));
            if (inv.getAttemptCount() >= maxAttempts) {
                inv.setSagaState(InvitationSagaState.FAILED);
            } else {
                inv.setSagaState(InvitationSagaState.PENDING);
            }
            invitations.save(inv);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int recoverStaleProcessing(Instant staleBefore, Instant now) {
        return invitations.markStaleProcessingAsCompensationRequired(
                staleBefore,
                now,
                "Timeout de procesamiento Saga; requiere verificación/compensación.",
                InvitationSagaState.PROCESSING,
                InvitationSagaState.COMPENSATION_REQUIRED
        );
    }

    private String truncate(String msg) {
        if (msg == null) return null;
        return msg.length() <= 950 ? msg : msg.substring(0, 950);
    }
}