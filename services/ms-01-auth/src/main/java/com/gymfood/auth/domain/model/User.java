package com.gymfood.auth.domain.model;

import java.util.Locale;

public final class User {

    public static final String EXTERNAL_IDENTITY_PASSWORD_MARKER = "{COGNITO_MANAGED}";

    private final Long id;
    private final String cognitoSub;
    private final String fullName;
    private final String email;
    private final String password;
    private final UserRole role;
    private final UserStatus status;
    private final long tokenVersion;

    private User(
            Long id,
            String cognitoSub,
            String fullName,
            String email,
            String password,
            UserRole role,
            UserStatus status,
            long tokenVersion
    ) {
        this.id = id;
        this.cognitoSub = cognitoSub;
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.role = role;
        this.status = status == null ? UserStatus.ACTIVE : status;
        this.tokenVersion = tokenVersion <= 0 ? 1L : tokenVersion;
    }

    public static User createNew(String fullName, String email, String encodedPassword, String role) {
        validateIdentityFields(fullName, email);
        if (encodedPassword == null || encodedPassword.isBlank()) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }
        return new User(
                null,
                null,
                fullName.trim(),
                normalizeEmail(email),
                encodedPassword,
                UserRole.from(role),
                UserStatus.ACTIVE,
                1L
        );
    }

    public static User createExternal(String cognitoSub, String fullName, String email, UserRole role) {
        validateIdentityFields(fullName, email);
        if (cognitoSub == null || cognitoSub.isBlank()) {
            throw new IllegalArgumentException("El identificador cognitoSub es obligatorio");
        }
        return new User(
                null,
                cognitoSub.trim(),
                fullName.trim(),
                normalizeEmail(email),
                EXTERNAL_IDENTITY_PASSWORD_MARKER,
                role == null ? UserRole.CLIENTE : role,
                UserStatus.ACTIVE,
                1L
        );
    }

    public static User rehydrate(Long id, String fullName, String email, String password, String role) {
        return new User(id, null, fullName, email, password, UserRole.from(role), UserStatus.ACTIVE, 1L);
    }

    public static User rehydrateFull(
            Long id,
            String cognitoSub,
            String fullName,
            String email,
            String password,
            String role,
            String status,
            long tokenVersion
    ) {
        UserStatus parsedStatus = (status == null || status.isBlank())
                ? UserStatus.ACTIVE
                : UserStatus.valueOf(status.trim().toUpperCase());
        return new User(id, cognitoSub, fullName, email, password, UserRole.from(role), parsedStatus, tokenVersion);
    }

    public User withId(Long id) {
        return new User(id, cognitoSub, fullName, email, password, role, status, tokenVersion);
    }

    public User withCognitoSub(String newSub) {
        return new User(id, newSub, fullName, email, password, role, status, tokenVersion);
    }

    public User deactivate() {
        return new User(id, cognitoSub, fullName, email, password, role, UserStatus.INACTIVE, tokenVersion + 1L);
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    private static void validateIdentityFields(String fullName, String email) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new IllegalArgumentException("Correo inválido");
        }
    }

    public Long id() { return id; }
    public String cognitoSub() { return cognitoSub; }
    public String fullName() { return fullName; }
    public String email() { return email; }
    public String password() { return password; }
    public UserRole role() { return role; }
    public UserStatus status() { return status; }
    public long tokenVersion() { return tokenVersion; }
}