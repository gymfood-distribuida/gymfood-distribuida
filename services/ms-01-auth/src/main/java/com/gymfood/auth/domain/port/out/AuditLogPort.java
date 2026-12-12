package com.gymfood.auth.domain.port.out;

public interface AuditLogPort {
    void record(String eventType, String actorEmail, String targetEmail, String operationId, String details);
}