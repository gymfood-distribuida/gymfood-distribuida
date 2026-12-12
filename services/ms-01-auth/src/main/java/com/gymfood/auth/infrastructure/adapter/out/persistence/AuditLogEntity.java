package com.gymfood.auth.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "auth_audit_logs")
public class AuditLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Column(name = "actor_email")
    private String actorEmail;

    @Column(name = "target_email")
    private String targetEmail;

    @Column(name = "operation_id", length = 64)
    private String operationId;

    @Column(length = 1000)
    private String details;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public AuditLogEntity() {}

    public AuditLogEntity(String eventType, String actorEmail, String targetEmail, String operationId, String details) {
        this.eventType = eventType;
        this.actorEmail = actorEmail;
        this.targetEmail = targetEmail;
        this.operationId = operationId;
        this.details = details;
    }

    public Long getId() { return id; }
    public String getEventType() { return eventType; }
    public String getActorEmail() { return actorEmail; }
    public String getTargetEmail() { return targetEmail; }
    public String getOperationId() { return operationId; }
    public String getDetails() { return details; }
    public Instant getCreatedAt() { return createdAt; }
}