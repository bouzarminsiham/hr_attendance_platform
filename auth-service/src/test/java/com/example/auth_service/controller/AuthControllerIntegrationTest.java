package com.example.auth_service.controller;

import tools.jackson.databind.json.JsonMapper;
import com.example.auth_service.dto.CreateAdminRequest;
import com.example.auth_service.dto.LoginRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
//import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AuthControllerIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper objectMapper;

    @Test
    void login_withNonExistentUser_shouldReturn401() throws Exception {
        LoginRequest request = new LoginRequest("ghost@test.com", "anyPassword123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_CREDENTIALS"));
    }

    @Test
    void login_withInvalidEmailFormat_shouldReturn400() throws Exception {
        LoginRequest request = new LoginRequest("not-an-email", "anyPassword123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createUser_withoutAuthentication_shouldReturn403() throws Exception {
        CreateAdminRequest request = new CreateAdminRequest("new@test.com", "password123");

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    // ---------- endpoints internes (employee-service) ----------

    private static final String CLE_INTERNE = "test-internal-key";

    @Test
    void internalCreate_withoutKey_shouldReturn403() throws Exception {
        mockMvc.perform(post("/internal/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"emp1@test.com\",\"roleUser\":\"EMPLOYE\",\"employeId\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void internalCreate_withWrongKey_shouldReturn403() throws Exception {
        mockMvc.perform(post("/internal/users")
                        .header("X-Internal-Key", "mauvaise-cle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"emp2@test.com\",\"roleUser\":\"EMPLOYE\",\"employeId\":2}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void internal_createThenDuplicateThenDeactivate() throws Exception {
        String body = "{\"email\":\"emp3@test.com\",\"roleUser\":\"EMPLOYE\",\"employeId\":3}";

        mockMvc.perform(post("/internal/users")
                        .header("X-Internal-Key", CLE_INTERNE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        // même email / même employé : 409 (contrat avec employee-service)
        mockMvc.perform(post("/internal/users")
                        .header("X-Internal-Key", CLE_INTERNE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/internal/users/by-employe/3/status")
                        .header("X-Internal-Key", CLE_INTERNE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actif\":false}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void internalStatus_unknownEmploye_shouldReturn404() throws Exception {
        mockMvc.perform(patch("/internal/users/by-employe/9999/status")
                        .header("X-Internal-Key", CLE_INTERNE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actif\":false}"))
                .andExpect(status().isNotFound());
    }
}