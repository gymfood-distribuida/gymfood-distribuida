package com.gymfood.auth.domain.model;

public enum InvitationSagaState {
    PENDING,
    PROCESSING,
    COMPLETED,
    COMPENSATION_REQUIRED,
    FAILED
}