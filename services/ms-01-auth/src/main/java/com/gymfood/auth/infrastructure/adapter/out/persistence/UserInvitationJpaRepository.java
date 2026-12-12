package com.gymfood.auth.infrastructure.adapter.out.persistence;

import com.gymfood.auth.domain.model.InvitationSagaState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface UserInvitationJpaRepository extends JpaRepository<UserInvitationEntity, Long> {

    Optional<UserInvitationEntity> findByTokenHash(String tokenHash);

    List<UserInvitationEntity> findAllByOrderByCreatedAtDesc();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE UserInvitationEntity i
           SET i.sagaState = :processingState,
               i.operationId = :operationId,
               i.attemptCount = i.attemptCount + 1,
               i.processingStartedAt = :now,
               i.updatedAt = :now
         WHERE i.id = :id
           AND i.sagaState = :pendingState
           AND i.revokedAt IS NULL
           AND i.expiresAt > :now
           AND i.attemptCount < :maxAttempts
    """)
    int claimForProcessing(
            @Param("id") Long id,
            @Param("operationId") String operationId,
            @Param("now") Instant now,
            @Param("maxAttempts") int maxAttempts,
            @Param("pendingState") InvitationSagaState pendingState,
            @Param("processingState") InvitationSagaState processingState
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE UserInvitationEntity i
           SET i.sagaState = :compensationRequiredState,
               i.lastError = :reason,
               i.updatedAt = :now
         WHERE i.sagaState = :processingState
           AND i.processingStartedAt < :staleBefore
    """)
    int markStaleProcessingAsCompensationRequired(
            @Param("staleBefore") Instant staleBefore,
            @Param("now") Instant now,
            @Param("reason") String reason,
            @Param("processingState") InvitationSagaState processingState,
            @Param("compensationRequiredState") InvitationSagaState compensationRequiredState
    );
}