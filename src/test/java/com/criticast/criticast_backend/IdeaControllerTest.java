package com.criticast.criticast_backend;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class IdeaControllerTest extends AbstractIntegrationTest {

    // ------------------------------------------------------------------ helpers

    private String registerAndGetToken(String email, String role) throws Exception {
        String body = """
                {"email":"%s","name":"User","password":"password123","role":"%s"}
                """.formatted(email, role);

        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(response).get("token").asText();
    }

    private long createAndPublishIdea(String creatorToken) throws Exception {
        String createBody = """
                {"title":"Test Idea","description":"A test description for the idea","genre":"DRAMA"}
                """;

        String createResponse = mockMvc.perform(post("/api/ideas")
                        .header("Authorization", "Bearer " + creatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        long ideaId = objectMapper.readTree(createResponse).get("id").asLong();

        mockMvc.perform(patch("/api/ideas/" + ideaId + "/publish")
                        .header("Authorization", "Bearer " + creatorToken))
                .andExpect(status().isOk());

        return ideaId;
    }

    // ------------------------------------------------------------------ tests

    @Test
    void createIdea_asCreator_returns201() throws Exception {
        String token = registerAndGetToken("creator@test.com", "CREATOR");

        String body = """
                {"title":"My Drama","description":"A compelling story about perseverance","genre":"DRAMA"}
                """;

        mockMvc.perform(post("/api/ideas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.genre").value("DRAMA"));
    }

    @Test
    void createIdea_asViewer_returns403() throws Exception {
        String token = registerAndGetToken("viewer@test.com", "VIEWER");

        String body = """
                {"title":"My Drama","description":"A compelling story about perseverance","genre":"DRAMA"}
                """;

        mockMvc.perform(post("/api/ideas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void createIdea_unauthenticated_returns401() throws Exception {
        String body = """
                {"title":"My Drama","description":"A compelling story about perseverance","genre":"DRAMA"}
                """;

        mockMvc.perform(post("/api/ideas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void publishIdea_byOwner_changesStatusToPublished() throws Exception {
        String token = registerAndGetToken("creator2@test.com", "CREATOR");

        String createBody = """
                {"title":"Thriller Plot","description":"A suspenseful tale of mystery","genre":"THRILLER"}
                """;

        String createResponse = mockMvc.perform(post("/api/ideas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        long ideaId = objectMapper.readTree(createResponse).get("id").asLong();

        mockMvc.perform(patch("/api/ideas/" + ideaId + "/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
    }

    @Test
    void publishIdea_byNonOwner_returns400() throws Exception {
        String ownerToken = registerAndGetToken("owner@test.com", "CREATOR");
        String otherToken = registerAndGetToken("other@test.com", "CREATOR");

        String createBody = """
                {"title":"My Idea","description":"A story only the owner should publish","genre":"COMEDY"}
                """;

        String createResponse = mockMvc.perform(post("/api/ideas")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        long ideaId = objectMapper.readTree(createResponse).get("id").asLong();

        mockMvc.perform(patch("/api/ideas/" + ideaId + "/publish")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getIdeaById_public_returns200() throws Exception {
        String token = registerAndGetToken("creator3@test.com", "CREATOR");
        long ideaId = createAndPublishIdea(token);

        mockMvc.perform(get("/api/ideas/" + ideaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ideaId));
    }

    @Test
    void getIdeaById_notFound_returns404() throws Exception {
        mockMvc.perform(get("/api/ideas/9999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateIdea_byOwner_updatesTitle() throws Exception {
        String token = registerAndGetToken("creator4@test.com", "CREATOR");

        String createBody = """
                {"title":"Original Title","description":"Original description for this idea","genre":"ACTION"}
                """;

        String createResponse = mockMvc.perform(post("/api/ideas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        long ideaId = objectMapper.readTree(createResponse).get("id").asLong();

        String updateBody = """
                {"title":"Updated Title","description":"Updated description for this idea","genre":"ACTION"}
                """;

        mockMvc.perform(put("/api/ideas/" + ideaId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Title"));
    }

    @Test
    void deleteIdea_byOwner_returns204() throws Exception {
        String token = registerAndGetToken("creator5@test.com", "CREATOR");

        String createBody = """
                {"title":"To Be Deleted","description":"This idea will be deleted shortly","genre":"HORROR"}
                """;

        String createResponse = mockMvc.perform(post("/api/ideas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        long ideaId = objectMapper.readTree(createResponse).get("id").asLong();

        mockMvc.perform(delete("/api/ideas/" + ideaId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/ideas/" + ideaId))
                .andExpect(status().isNotFound());
    }

    @Test
    void shortlistIdea_asProducer_returns200() throws Exception {
        String creatorToken  = registerAndGetToken("creator6@test.com", "CREATOR");
        String producerToken = registerAndGetToken("producer@test.com", "PRODUCER");
        long ideaId = createAndPublishIdea(creatorToken);

        mockMvc.perform(patch("/api/ideas/" + ideaId + "/shortlist")
                        .header("Authorization", "Bearer " + producerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"));
    }
}
