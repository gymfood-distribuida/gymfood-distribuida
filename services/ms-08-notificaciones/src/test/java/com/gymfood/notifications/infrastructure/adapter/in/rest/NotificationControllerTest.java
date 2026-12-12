package com.gymfood.notifications.infrastructure.adapter.in.rest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void welcomeIsRecordedAndListed() throws Exception {
        mockMvc.perform(post("/api/notifications/welcome")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ana@gymfood.com","fullName":"Ana Perez","role":"JEFE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.event").value("USER_REGISTERED"))
                .andExpect(jsonPath("$.role").value("JEFE"))
                .andExpect(jsonPath("$.message").value(containsString("Ana Perez")))
                .andExpect(jsonPath("$.status").value(anyOf(
                        containsString("ENVIADO_A_N8N"),
                        containsString("N8N_INACTIVO_O_EN_TEST")
                )));

        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("ana@gymfood.com"));
    }

    @Test
    void corsPreflightAllowsExpoWebAndTraceHeaders() throws Exception {
        mockMvc.perform(options("/api/notifications")
                        .header("Origin", "http://localhost:8082")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Content-Type, Authorization, traceparent, tracestate"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:8082"))
                .andExpect(header().string("Access-Control-Allow-Headers", containsString("traceparent")));
    }

    @Test
    void internalInvitationDispatchRejectsMissingOrInvalidServiceKey() throws Exception {
        String body = """
                {
                  "recipientEmail": "nuevo.jefe@gymfood.com",
                  "role": "JEFE",
                  "invitationLink": "http://localhost:4200/invitation/accept#token=secret-token-123",
                  "expiresAt": "2026-12-10T20:00:00Z"
                }
                """;

        mockMvc.perform(post("/api/internal/invitations/dispatch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(post("/api/internal/invitations/dispatch")
                        .header("X-Internal-Service-Key", "clave-incorrecta")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void internalInvitationDispatchAcceptsValidServiceKeyAndDoesNotPersistTokenInHistory() throws Exception {
        String body = """
                {
                  "recipientEmail": "empleado.nuevo@gymfood.com",
                  "role": "EMPLEADO",
                  "invitationLink": "http://localhost:4200/invitation/accept#token=secret-token-xyz",
                  "expiresAt": "2026-12-10T20:00:00Z"
                }
                """;

        mockMvc.perform(post("/api/internal/invitations/dispatch")
                        .header("X-Internal-Service-Key", "gymfood-local-internal-key-2026")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recipientEmail").value("empleado.nuevo@gymfood.com"))
                .andExpect(jsonPath("$.role").value("EMPLEADO"))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-10T20:00:00Z"))
                .andExpect(jsonPath("$.status").value(anyOf(
                        containsString("ENVIADO_A_N8N"),
                        containsString("N8N_INACTIVO_O_EN_TEST")
                )))
                .andExpect(content().string(not(containsString("#token="))))
                .andExpect(content().string(not(containsString("secret-token-xyz"))));

        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("#token="))))
                .andExpect(content().string(not(containsString("empleado.nuevo@gymfood.com"))));
    }
}
