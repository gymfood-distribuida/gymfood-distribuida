package com.gymfood.auth.infrastructure.adapter.out.identity;

import com.gymfood.auth.domain.exception.EmailAlreadyRegisteredException;
import com.gymfood.auth.domain.model.ProvisionedIdentity;
import com.gymfood.auth.domain.model.User;
import com.gymfood.auth.domain.model.UserRole;
import com.gymfood.auth.domain.port.out.IdentityProviderPort;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Adaptador local 100 % offline para Docker Compose y pruebas automatizadas sin AWS.
 */
public class LocalIdentityAdapter implements IdentityProviderPort {

    private final Map<String, LocalRecord> directory = new ConcurrentHashMap<>();
    private final Set<String> disabledEmails = ConcurrentHashMap.newKeySet();

    public record LocalRecord(String sub, UserRole role, String createdByOperationId) {}

    @Override
    public ProvisionedIdentity provisionInvitedUser(
            String operationId,
            String email,
            String fullName,
            String rawPassword,
            UserRole role,
            String knownCreatedSub
    ) {
        String key = User.normalizeEmail(email);
        LocalRecord existing = directory.get(key);

        if (existing != null) {
            if (knownCreatedSub == null || !knownCreatedSub.equals(existing.sub())) {
                throw new EmailAlreadyRegisteredException("Identidad preexistente en directorio local");
            }
            directory.put(key, new LocalRecord(existing.sub(), role, operationId));
            return new ProvisionedIdentity(existing.sub(), true);
        }

        String newSub = "local-sub-" + UUID.randomUUID();
        directory.put(key, new LocalRecord(newSub, role, operationId));
        return new ProvisionedIdentity(newSub, true);
    }

    @Override
    public void compensateProvisionedUser(String operationId, String cognitoSub, String email) {
        String key = User.normalizeEmail(email);
        LocalRecord existing = directory.get(key);
        if (existing == null) {
            return;
        }
        if (cognitoSub == null || !cognitoSub.equals(existing.sub())) {
            throw new IllegalStateException("Sub no coincide en compensación local");
        }
        directory.remove(key);
    }

    @Override
    public String ensureRootAdminIdentity(String email, String fullName) {
        String key = User.normalizeEmail(email);
        LocalRecord existing = directory.get(key);
        if (existing != null) {
            return existing.sub();
        }
        String sub = "local-admin-" + UUID.randomUUID();
        directory.put(key, new LocalRecord(sub, UserRole.ADMIN, "BOOTSTRAP"));
        return sub;
    }

    @Override
    public void ensureUserInGroup(String email, UserRole role) {
        String key = User.normalizeEmail(email);
        directory.computeIfPresent(key, (k, v) -> new LocalRecord(v.sub(), role, v.createdByOperationId()));
    }

    @Override
    public void disableAndSignOutUser(String email) {
        disabledEmails.add(User.normalizeEmail(email));
    }

    public void registerPreexistingExternalAccount(String email, String sub, UserRole role) {
        directory.put(User.normalizeEmail(email), new LocalRecord(sub, role, "EXTERNAL_PREEXISTING"));
    }

    public boolean isDisabled(String email) {
        return disabledEmails.contains(User.normalizeEmail(email));
    }

    public void clear() {
        directory.clear();
        disabledEmails.clear();
    }
}