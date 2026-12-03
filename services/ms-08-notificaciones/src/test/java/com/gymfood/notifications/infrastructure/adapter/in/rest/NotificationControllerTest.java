package com.gymfood.notifications.infrastructure.adapter.in.rest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.anyOf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
}
