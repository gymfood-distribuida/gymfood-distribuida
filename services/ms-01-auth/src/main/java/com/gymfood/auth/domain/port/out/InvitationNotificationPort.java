package com.gymfood.auth.domain.port.out;

import com.gymfood.auth.domain.model.UserRole;

import java.time.Instant;

public interface InvitationNotificationPort {
    void sendInvitationLink(String recipientEmail, UserRole role, String invitationLink, Instant expiresAt);
}