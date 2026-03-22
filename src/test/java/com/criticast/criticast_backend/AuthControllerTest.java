package com.criticast.criticast_backend;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthControllerTest extends AbstractIntegrationTest {

    // ------------------------------------------------------------------ helpers

    private String register(String email, String password) throws Exception {
        String body = """
                {"email":"%s","name":"Test User","password":"%s"}
                """.formatted(email, password);

        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(response).get("token").asText();
    }

    private String[] registerFull(String email, String password) throws Exception {
        String body = """
                {"email":"%s","name":"Test User","password":"%s"}
                """.formatted(email, password);

        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        var node = objectMapper.readTree(response);
        return new String[]{ node.get("token").asText(), node.get("refreshToken").asText() };
    }

    // ------------------------------------------------------------------ tests

    @Test
    void register_returnsTokenAndRefreshToken() throws Exception {
        String body = """
                {"email":"alice@test.com","name":"Alice","password":"password123"}
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.expiresIn").isNumber());
    }

    @Test
    void register_duplicateEmail_returns400() throws Exception {
        register("bob@test.com", "password123");

        String body = """
                {"email":"bob@test.com","name":"Bob Again","password":"password123"}
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_shortPassword_returns400() throws Exception {
        String body = """
                {"email":"carol@test.com","name":"Carol","password":"short"}
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_validCredentials_returnsTokens() throws Exception {
        register("dave@test.com", "password123");

        String body = """
                {"email":"dave@test.com","password":"password123"}
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        register("eve@test.com", "password123");

        String body = """
                {"email":"eve@test.com","password":"wrongpassword"}
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_unknownEmail_returns401() throws Exception {
        String body = """
                {"email":"nobody@test.com","password":"password123"}
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_validToken_returnsNewTokenPair() throws Exception {
        String[] tokens = registerFull("frank@test.com", "password123");
        String refreshToken = tokens[1];

        String body = """
                {"refreshToken":"%s"}
                """.formatted(refreshToken);

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());
    }

    @Test
    void refresh_afterRotation_oldTokenIsRevoked() throws Exception {
        String[] tokens = registerFull("grace@test.com", "password123");
        String oldRefreshToken = tokens[1];

        // First rotation — consumes the old token
        String rotateBody = """
                {"refreshToken":"%s"}
                """.formatted(oldRefreshToken);

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rotateBody))
                .andExpect(status().isOk());

        // Second attempt with the same (now revoked) token must fail
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rotateBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void logout_revokesRefreshToken() throws Exception {
        String[] tokens = registerFull("henry@test.com", "password123");
        String refreshToken = tokens[1];

        String body = """
                {"refreshToken":"%s"}
                """.formatted(refreshToken);

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNoContent());

        // Refreshing after logout must fail
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refresh_invalidToken_returns400() throws Exception {
        String body = """
                {"refreshToken":"not-a-real-token"}
                """;

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }
}
