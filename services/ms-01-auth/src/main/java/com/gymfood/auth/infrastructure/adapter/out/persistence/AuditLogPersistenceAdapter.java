package com.gymfood.auth.infrastructure.adapter.out.persistence;

import com.gymfood.auth.domain.port.out.AuditLogPort;

public class AuditLogPersistenceAdapter implements AuditLogPort {

    private final AuditLogJpaRepository repository;

    public AuditLogPersistenceAdapter(AuditLogJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void record(String eventType, String actorEmail, String targetEmail, String operationId, String details) {
        repository.save(new AuditLogEntity(eventType, actorEmail, targetEmail, operationId, details));
    }
}