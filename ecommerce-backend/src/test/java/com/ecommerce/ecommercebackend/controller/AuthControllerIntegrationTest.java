package com.ecommerce.ecommercebackend.controller;

import com.ecommerce.ecommercebackend.dto.request.LoginRequest;
import com.ecommerce.ecommercebackend.dto.request.RegisterRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("AuthController — Tests d'intégration")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuthControllerIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
        .withDatabaseName("ecommerce_test")
        .withUsername("test")
        .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",      postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.flyway.enabled",           () -> "false");
        registry.add("spring.data.redis.host",          () -> "localhost");
        registry.add("jwt.secret", () -> "dGVzdC1zZWNyZXQta2V5LW1pbmltdW0tMjU2LWJpdHMtZm9yLXRlc3Rpbmct");
        registry.add("jwt.access-token-expiration",     () -> "900000");
        registry.add("jwt.refresh-token-expiration",    () -> "604800000");
        registry.add("stripe.secret-key",               () -> "sk_test_dummy");
        registry.add("stripe.webhook-secret",           () -> "whsec_dummy");
        registry.add("cloudinary.cloud-name",           () -> "test");
        registry.add("cloudinary.api-key",              () -> "test");
        registry.add("cloudinary.api-secret",           () -> "test");
    }

    @Autowired MockMvc       mockMvc;
    @Autowired ObjectMapper  objectMapper;

    private static String accessToken;

    // ----------------------------------------------------------------
    // Inscription
    // ----------------------------------------------------------------

    @Test
    @Order(1)
    @DisplayName("POST /auth/register → 201 avec tokens")
    void register_returns201() throws Exception {
        RegisterRequest req = new RegisterRequest(
            "Test", "User", "test.integration@shopmg.mg",
            "Password@1234", "+261320000000"
        );

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.data.user.role").value("CLIENT"))
            .andReturn();

        String body = result.getResponse().getContentAsString();
        accessToken = objectMapper.readTree(body).path("data").path("accessToken").asText();
        assertThat(accessToken).isNotBlank();
    }

    @Test
    @Order(2)
    @DisplayName("POST /auth/register → 400 si email déjà utilisé")
    void register_duplicateEmail_returns400() throws Exception {
        RegisterRequest req = new RegisterRequest(
            "Test", "User", "test.integration@shopng.mg",
            "Password@1234", null
        );

        // 1er enregistrement
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated());

        // 2ème avec le même email → 400
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("déjà")));
    }

    @Test
    @Order(3)
    @DisplayName("POST /auth/register → 400 si validation échoue (email invalide)")
    void register_invalidEmail_returns400() throws Exception {
        RegisterRequest req = new RegisterRequest("A", "B", "pas-un-email", "Password@1", null);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details.email").exists());
    }

    // ----------------------------------------------------------------
    // Connexion
    // ----------------------------------------------------------------

    @Test
    @Order(4)
    @DisplayName("POST /auth/login → 200 avec tokens valides")
    void login_success() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new LoginRequest("test.integration@shopng.mg", "Password@1234"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.data.refreshToken").isNotEmpty());
    }

    @Test
    @Order(5)
    @DisplayName("POST /auth/login → 400 sur mauvais mot de passe")
    void login_wrongPassword_returns400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new LoginRequest("test.integration@shopng.mg", "WrongPass@1"))))
            .andExpect(status().isBadRequest());
    }

    // ----------------------------------------------------------------
    // Profil (route protégée)
    // ----------------------------------------------------------------

    @Test
    @Order(6)
    @DisplayName("GET /auth/me → 200 avec token valide")
    void getMe_withValidToken_returns200() throws Exception {
        if (accessToken == null) return;

        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.email").value("test.integration@shopng.mg"));
    }

    @Test
    @Order(7)
    @DisplayName("GET /auth/me → 401 sans token")
    void getMe_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized());
    }
}
