package com.gymfood.auth.domain.model;

/**
 * Resultado del aprovisionamiento en el proveedor de identidad.
 * {@code createdByThisOperation} garantiza que la compensación jamás borre cuentas preexistentes.
 */
public record ProvisionedIdentity(
        String cognitoSub,
        boolean createdByThisOperation
) {}