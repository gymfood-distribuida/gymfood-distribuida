package com.gymfood.notifications.domain.model;

import java.time.Instant;
import java.util.Locale;

/**
 * Mensaje de invitación de dominio. Java puro (sin dependencias Spring).
 * Nunca expone invitationLink en {@link #toString()}.
 */
public record InvitationMessage(
        String recipientEmail,
        String role,
        String subject,
        String htmlBody,
        String invitationLink,
        String expiresAt,
        String timestamp
) {
    public static InvitationMessage create(
            String recipientEmail,
            String role,
            String invitationLink,
            String expiresAt
    ) {
        if (recipientEmail == null || recipientEmail.isBlank() || !recipientEmail.contains("@")) {
            throw new IllegalArgumentException("Correo de invitado inválido");
        }
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("El rol de invitación es obligatorio");
        }
        if (invitationLink == null || invitationLink.isBlank()) {
            throw new IllegalArgumentException("El enlace de invitación es obligatorio");
        }
        if (expiresAt == null || expiresAt.isBlank()) {
            throw new IllegalArgumentException("La fecha de expiración es obligatoria");
        }

        String normalizedEmail = recipientEmail.trim().toLowerCase(Locale.ROOT);
        String normalizedRole = role.trim().toUpperCase(Locale.ROOT);
        String safeSubject = "Invitación oficial a GymFood — Activa tu cuenta (" + normalizedRole + ")";
        String html = buildHtmlTemplate(normalizedEmail, normalizedRole, invitationLink.trim(), expiresAt.trim());

        return new InvitationMessage(
                normalizedEmail,
                normalizedRole,
                safeSubject,
                html,
                invitationLink.trim(),
                expiresAt.trim(),
                Instant.now().toString()
        );
    }

    private static String buildHtmlTemplate(
            String email,
            String role,
            String invitationLink,
            String expiresAt
    ) {
        String escapedEmail = escapeHtml(email);
        String escapedRole = escapeHtml(role);
        String escapedLink = escapeHtml(invitationLink);
        String escapedExpiresAt = escapeHtml(expiresAt);

        return """
                <div style="font-family:Inter,Arial,sans-serif;background:#f4f4f5;padding:32px 16px;color:#09090b;">
                  <div style="max-width:560px;margin:0 auto;background:#ffffff;border:1px solid #e4e4e7;border-radius:6px;overflow:hidden;">
                    <div style="background:#09090b;padding:24px 28px;border-bottom:4px solid #d91e2a;">
                      <div style="font-size:24px;font-weight:800;letter-spacing:0.04em;color:#ffffff;">
                        GYM<span style="color:#d91e2a;">FOOD</span>
                      </div>
                      <div style="font-size:11px;font-weight:700;letter-spacing:0.12em;color:#a1a1aa;margin-top:4px;">
                        SUPLEMENTOS Y NUTRICIÓN · QUITO, ECUADOR
                      </div>
                    </div>
                    <div style="padding:28px;">
                      <span style="display:inline-block;background:#fef08a;color:#854d0e;font-size:11px;font-weight:800;padding:4px 8px;border-radius:4px;letter-spacing:0.06em;">
                        INVITACIÓN OFICIAL · ROL %s
                      </span>
                      <h1 style="font-size:22px;margin:14px 0 10px;color:#09090b;">
                        Activa tu acceso interno en GymFood
                      </h1>
                      <p style="font-size:14px;line-height:1.6;color:#3f3f46;margin:0 0 18px;">
                        Se ha generado una invitación personal para <strong>%s</strong> con rol <strong>%s</strong>.
                        Haz clic en el siguiente botón para definir tu contraseña y activar tu cuenta:
                      </p>
                      <div style="margin:24px 0;">
                        <a href="%s" style="display:inline-block;background:#d91e2a;color:#ffffff;text-decoration:none;font-weight:700;font-size:14px;padding:12px 22px;border-radius:4px;">
                          Aceptar Invitación y Activar Cuenta →
                        </a>
                      </div>
                      <p style="font-size:12px;color:#71717a;line-height:1.5;margin:0 0 8px;">
                        Fecha límite de activación: <strong>%s</strong>
                      </p>
                      <p style="font-size:12px;color:#71717a;line-height:1.5;margin:0;">
                        Por seguridad, este enlace es de un solo uso y no debe compartirse con terceros.
                      </p>
                    </div>
                  </div>
                </div>
                """.formatted(escapedRole, escapedEmail, escapedRole, escapedLink, escapedExpiresAt);
    }

    private static String escapeHtml(String input) {
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    @Override
    public String toString() {
        return "InvitationMessage[recipientEmail=" + recipientEmail
                + ", role=" + role
                + ", expiresAt=" + expiresAt
                + ", invitationLink=[REDACTED]]";
    }
}
