package com.gymfood.auth.infrastructure.adapter.out.identity;

import com.gymfood.auth.domain.exception.EmailAlreadyRegisteredException;
import com.gymfood.auth.domain.model.ProvisionedIdentity;
import com.gymfood.auth.domain.model.UserRole;
import com.gymfood.auth.domain.port.out.IdentityProviderPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminAddUserToGroupRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminCreateUserRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminCreateUserResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminDeleteUserRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminDisableUserRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminGetUserRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminGetUserResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminSetUserPasswordRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminUpdateUserAttributesRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminUserGlobalSignOutRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AttributeType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ListUsersRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.MessageActionType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserNotFoundException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserType;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class CognitoIdentityAdapter implements IdentityProviderPort {

    private static final Logger log = LoggerFactory.getLogger(CognitoIdentityAdapter.class);

    private final CognitoIdentityProviderClient cognito;
    private final String userPoolId;

    public CognitoIdentityAdapter(CognitoIdentityProviderClient cognito, String userPoolId) {
        this.cognito = cognito;
        this.userPoolId = userPoolId;
    }

    @Override
    public ProvisionedIdentity provisionInvitedUser(
            String operationId,
            String email,
            String fullName,
            String rawPassword,
            UserRole role,
            String knownCreatedSub
    ) {
        Optional<String> existingSub = findUserSub(email);

        if (existingSub.isPresent()) {
            String currentSub = existingSub.get();
            if (knownCreatedSub == null || !knownCreatedSub.equals(currentSub)) {
                throw new EmailAlreadyRegisteredException(
                        "El correo ya existe en Cognito y no pertenece a esta operación Saga"
                );
            }
            cognito.adminSetUserPassword(AdminSetUserPasswordRequest.builder()
                    .userPoolId(userPoolId)
                    .username(email)
                    .password(rawPassword)
                    .permanent(true)
                    .build());
            cognito.adminUpdateUserAttributes(AdminUpdateUserAttributesRequest.builder()
                    .userPoolId(userPoolId)
                    .username(email)
                    .userAttributes(
                            AttributeType.builder().name("email_verified").value("true").build(),
                            AttributeType.builder().name("name").value(fullName).build()
                    )
                    .build());
            ensureUserInGroup(email, role);
            return new ProvisionedIdentity(currentSub, true);
        }

        AdminCreateUserResponse created = cognito.adminCreateUser(AdminCreateUserRequest.builder()
                .userPoolId(userPoolId)
                .username(email)
                .messageAction(MessageActionType.SUPPRESS)
                .userAttributes(
                        AttributeType.builder().name("email").value(email).build(),
                        AttributeType.builder().name("email_verified").value("true").build(),
                        AttributeType.builder().name("name").value(fullName).build()
                )
                .build());

        String sub = extractSub(created.user().attributes())
                .orElseGet(() -> findUserSub(email).orElseThrow(() ->
                        new IllegalStateException("Cognito no devolvió el atributo sub del usuario creado")));

        cognito.adminSetUserPassword(AdminSetUserPasswordRequest.builder()
                .userPoolId(userPoolId)
                .username(email)
                .password(rawPassword)
                .permanent(true)
                .build());

        ensureUserInGroup(email, role);
        return new ProvisionedIdentity(sub, true);
    }

    @Override
    public void compensateProvisionedUser(String operationId, String cognitoSub, String email) {
        if (cognitoSub == null || cognitoSub.isBlank()) {
            throw new IllegalArgumentException("Se requiere cognitoSub para ejecutar compensación quirúrgica");
        }

        Optional<String> currentSub = findUserSub(email);
        if (currentSub.isEmpty()) {
            log.info("Compensación idempotente: usuario {} ya no existe en Cognito (operationId={})", email, operationId);
            return;
        }

        if (!cognitoSub.equals(currentSub.get())) {
            throw new IllegalStateException(
                    "Abortando compensación: el sub actual en Cognito no coincide con el sub creado por operationId=" + operationId
            );
        }

        cognito.adminDeleteUser(AdminDeleteUserRequest.builder()
                .userPoolId(userPoolId)
                .username(email)
                .build());
    }

    @Override
    public String ensureRootAdminIdentity(String email, String fullName) {
        Optional<String> existingSub = findUserSub(email);
        if (existingSub.isPresent()) {
            ensureUserInGroup(email, UserRole.ADMIN);
            return existingSub.get();
        }

        AdminCreateUserResponse created = cognito.adminCreateUser(AdminCreateUserRequest.builder()
                .userPoolId(userPoolId)
                .username(email)
                .userAttributes(
                        AttributeType.builder().name("email").value(email).build(),
                        AttributeType.builder().name("email_verified").value("true").build(),
                        AttributeType.builder().name("name").value(fullName).build()
                )
                .build());

        String sub = extractSub(created.user().attributes())
                .orElseGet(() -> findUserSub(email).orElseThrow());
        ensureUserInGroup(email, UserRole.ADMIN);
        return sub;
    }

    @Override
    public void ensureUserInGroup(String email, UserRole role) {
        cognito.adminAddUserToGroup(AdminAddUserToGroupRequest.builder()
                .userPoolId(userPoolId)
                .username(resolveCognitoUsername(email))
                .groupName(role.name())
                .build());
    }

    @Override
    public void disableAndSignOutUser(String email) {
        String username = resolveCognitoUsername(email);
        try {
            cognito.adminDisableUser(AdminDisableUserRequest.builder()
                    .userPoolId(userPoolId)
                    .username(username)
                    .build());
            cognito.adminUserGlobalSignOut(AdminUserGlobalSignOutRequest.builder()
                    .userPoolId(userPoolId)
                    .username(username)
                    .build());
        } catch (UserNotFoundException ex) {
            log.warn("Usuario {} no encontrado en Cognito al desactivar", email);
        }
    }

    private Optional<String> findUserSub(String email) {
        try {
            AdminGetUserResponse user = cognito.adminGetUser(AdminGetUserRequest.builder()
                    .userPoolId(userPoolId)
                    .username(resolveCognitoUsername(email))
                    .build());
            return extractSub(user.userAttributes());
        } catch (UserNotFoundException ex) {
            return Optional.empty();
        }
    }

    private String resolveCognitoUsername(String email) {
        var listed = cognito.listUsers(ListUsersRequest.builder()
                .userPoolId(userPoolId)
                .filter("email = \"" + email.replace("\"", "") + "\"")
                .limit(1)
                .build());
        if (listed.users() == null || listed.users().isEmpty()) {
            return email;
        }
        return listed.users().stream()
                .map(UserType::username)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(email);
    }

    private Optional<String> extractSub(List<AttributeType> attributes) {
        if (attributes == null) return Optional.empty();
        return attributes.stream()
                .filter(attr -> "sub".equals(attr.name()))
                .map(AttributeType::value)
                .findFirst();
    }
}