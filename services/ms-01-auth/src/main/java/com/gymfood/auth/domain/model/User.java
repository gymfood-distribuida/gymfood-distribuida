package com.gymfood.auth.domain.model;

/**
 * Agregado de usuario. Java puro: sin JPA ni Spring.
 * Factory Method: {@link #createNew(String, String, String, String)} centraliza la creación validada.
 */
public final class User {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String password;
    private final UserRole role;

    private User(Long id, String fullName, String email, String password, UserRole role) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.role = role;
    }

    /**
     * Factory Method. La contraseña entra ya codificada: el algoritmo (BCrypt) vive en el adaptador (DIP).
     */
    public static User createNew(String fullName, String email, String encodedPassword, String role) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new IllegalArgumentException("Correo inválido");
        }
        if (encodedPassword == null || encodedPassword.isBlank()) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }
        return new User(null, fullName.trim(), email.trim(), encodedPassword, UserRole.from(role));
    }

    /** Rehidrata un usuario persistido sin volver a validar el hash. */
    public static User rehydrate(Long id, String fullName, String email, String password, String role) {
        return new User(id, fullName, email, password, UserRole.from(role));
    }

    public User withId(Long id) {
        return new User(id, fullName, email, password, role);
    }

    public Long id() { return id; }
    public String fullName() { return fullName; }
    public String email() { return email; }
    public String password() { return password; }
    public UserRole role() { return role; }
}
