package com.gymfood.auth.infrastructure.adapter.out.identity;

import com.gymfood.auth.domain.model.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminAddUserToGroupRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminDisableUserRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminGetUserRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminGetUserResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminUserGlobalSignOutRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AttributeType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ListUsersRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ListUsersResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CognitoIdentityAdapterTest {

    private static final String POOL_ID = "us-east-1_pool";
    private static final String EMAIL = "ana\"quoted@gymfood.com";
    private static final String HOSTED_USERNAME = "google_123456";

    private CognitoIdentityProviderClient cognito;
    private CognitoIdentityAdapter adapter;

    @BeforeEach
    void setUp() {
        cognito = mock(CognitoIdentityProviderClient.class);
        adapter = new CognitoIdentityAdapter(cognito, POOL_ID);
    }

    @Test
    void adminCallsUseHostedUiUsernameResolvedFromEmail() {
        when(cognito.listUsers(any(ListUsersRequest.class))).thenReturn(ListUsersResponse.builder()
                .users(UserType.builder().username(HOSTED_USERNAME).build())
                .build());
        when(cognito.adminGetUser(any(AdminGetUserRequest.class))).thenReturn(AdminGetUserResponse.builder()
                .userAttributes(AttributeType.builder().name("sub").value("sub-hosted").build())
                .build());

        String sub = adapter.ensureRootAdminIdentity(EMAIL, "Ana Perez");
        adapter.ensureUserInGroup(EMAIL, UserRole.CLIENTE);
        adapter.disableAndSignOutUser(EMAIL);

        assertEquals("sub-hosted", sub);

        ArgumentCaptor<ListUsersRequest> listed = ArgumentCaptor.forClass(ListUsersRequest.class);
        verify(cognito, atLeastOnce()).listUsers(listed.capture());
        ListUsersRequest query = listed.getValue();
        assertEquals(POOL_ID, query.userPoolId());
        assertEquals("email = \"anaquoted@gymfood.com\"", query.filter());
        assertEquals(1, query.limit());

        ArgumentCaptor<AdminGetUserRequest> getUser = ArgumentCaptor.forClass(AdminGetUserRequest.class);
        verify(cognito).adminGetUser(getUser.capture());
        assertEquals(HOSTED_USERNAME, getUser.getValue().username());

        ArgumentCaptor<AdminAddUserToGroupRequest> group = ArgumentCaptor.forClass(AdminAddUserToGroupRequest.class);
        verify(cognito, atLeastOnce()).adminAddUserToGroup(group.capture());
        assertEquals(List.of(HOSTED_USERNAME, HOSTED_USERNAME), group.getAllValues().stream().map(AdminAddUserToGroupRequest::username).toList());
        assertEquals(List.of(UserRole.ADMIN.name(), UserRole.CLIENTE.name()), group.getAllValues().stream().map(AdminAddUserToGroupRequest::groupName).toList());

        ArgumentCaptor<AdminDisableUserRequest> disable = ArgumentCaptor.forClass(AdminDisableUserRequest.class);
        verify(cognito).adminDisableUser(disable.capture());
        assertEquals(HOSTED_USERNAME, disable.getValue().username());

        ArgumentCaptor<AdminUserGlobalSignOutRequest> signOut = ArgumentCaptor.forClass(AdminUserGlobalSignOutRequest.class);
        verify(cognito).adminUserGlobalSignOut(signOut.capture());
        assertEquals(HOSTED_USERNAME, signOut.getValue().username());
    }

    @Test
    void fallsBackToEmailWhenCognitoListIsEmpty() {
        when(cognito.listUsers(any(ListUsersRequest.class))).thenReturn(ListUsersResponse.builder()
                .users(List.of())
                .build());
        when(cognito.adminGetUser(any(AdminGetUserRequest.class))).thenReturn(AdminGetUserResponse.builder()
                .userAttributes(AttributeType.builder().name("sub").value("sub-email").build())
                .build());

        String sub = adapter.ensureRootAdminIdentity("ana@gymfood.com", "Ana Perez");
        adapter.disableAndSignOutUser("ana@gymfood.com");

        assertEquals("sub-email", sub);

        ArgumentCaptor<AdminGetUserRequest> getUser = ArgumentCaptor.forClass(AdminGetUserRequest.class);
        verify(cognito).adminGetUser(getUser.capture());
        assertEquals("ana@gymfood.com", getUser.getValue().username());

        ArgumentCaptor<AdminAddUserToGroupRequest> group = ArgumentCaptor.forClass(AdminAddUserToGroupRequest.class);
        verify(cognito).adminAddUserToGroup(group.capture());
        assertEquals("ana@gymfood.com", group.getValue().username());

        ArgumentCaptor<AdminDisableUserRequest> disable = ArgumentCaptor.forClass(AdminDisableUserRequest.class);
        verify(cognito).adminDisableUser(disable.capture());
        assertEquals("ana@gymfood.com", disable.getValue().username());

        ArgumentCaptor<AdminUserGlobalSignOutRequest> signOut = ArgumentCaptor.forClass(AdminUserGlobalSignOutRequest.class);
        verify(cognito).adminUserGlobalSignOut(signOut.capture());
        assertEquals("ana@gymfood.com", signOut.getValue().username());
    }
}
