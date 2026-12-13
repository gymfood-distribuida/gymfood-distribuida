package com.gymfood.auth.domain.port.out;

import com.gymfood.auth.domain.model.ProvisionedIdentity;
import com.gymfood.auth.domain.model.UserRole;

public interface IdentityProviderPort {

    ProvisionedIdentity provisionInvitedUser(
            String operationId,
            String email,
            String fullName,
            String rawPassword,
            UserRole role,
            String knownCreatedSub
    );

    void compensateProvisionedUser(String operationId, String cognitoSub, String email);

    String ensureRootAdminIdentity(String email, String fullName);

    void ensureUserInGroup(String email, UserRole role);

    void disableAndSignOutUser(String email);
}