package com.criticast.criticast_backend;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ReviewControllerTest extends AbstractIntegrationTest {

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

    /** Creates a DRAFT idea, publishes it, and returns its id. */
    private long createPublishedIdea(String creatorToken) throws Exception {
        String createBody = """
                {"title":"A Published Idea","description":"Description long enough to be valid","genre":"DRAMA"}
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
    void addReview_byAuthenticatedUser_returns201() throws Exception {
        String creatorToken  = registerAndGetToken("creator@reviews.com", "CREATOR");
        String reviewerToken = registerAndGetToken("reviewer@reviews.com", "VIEWER");
        long ideaId = createPublishedIdea(creatorToken);

        String body = """
                {"rating":4,"comment":"Really interesting concept!"}
                """;

        mockMvc.perform(post("/api/ideas/" + ideaId + "/reviews")
                        .header("Authorization", "Bearer " + reviewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(4))
                .andExpect(jsonPath("$.comment").value("Really interesting concept!"));
    }

    @Test
    void addReview_selfReview_returns400() throws Exception {
        String creatorToken = registerAndGetToken("selfreviewer@reviews.com", "CREATOR");
        long ideaId = createPublishedIdea(creatorToken);

        String body = """
                {"rating":5,"comment":"I love my own idea!"}
                """;

        mockMvc.perform(post("/api/ideas/" + ideaId + "/reviews")
                        .header("Authorization", "Bearer " + creatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addReview_unauthenticated_returns401() throws Exception {
        String creatorToken = registerAndGetToken("creator2@reviews.com", "CREATOR");
        long ideaId = createPublishedIdea(creatorToken);

        String body = """
                {"rating":3,"comment":"Interesting but needs work"}
                """;

        mockMvc.perform(post("/api/ideas/" + ideaId + "/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void addReview_upsert_updatesExistingReview() throws Exception {
        String creatorToken  = registerAndGetToken("creator3@reviews.com", "CREATOR");
        String reviewerToken = registerAndGetToken("reviewer3@reviews.com", "VIEWER");
        long ideaId = createPublishedIdea(creatorToken);

        String firstBody  = """
                {"rating":2,"comment":"Not great"}
                """;
        String secondBody = """
                {"rating":5,"comment":"Changed my mind, love it!"}
                """;

        mockMvc.perform(post("/api/ideas/" + ideaId + "/reviews")
                        .header("Authorization", "Bearer " + reviewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstBody))
                .andExpect(status().isCreated());

        // Second review on the same idea by the same user — should update, not duplicate
        mockMvc.perform(post("/api/ideas/" + ideaId + "/reviews")
                        .header("Authorization", "Bearer " + reviewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5));

        // Only one review should exist for this idea
        mockMvc.perform(get("/api/ideas/" + ideaId + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void getReviews_byIdeaId_returnsPaginatedResults() throws Exception {
        String creatorToken   = registerAndGetToken("creator4@reviews.com", "CREATOR");
        String reviewer1Token = registerAndGetToken("reviewer4a@reviews.com", "VIEWER");
        String reviewer2Token = registerAndGetToken("reviewer4b@reviews.com", "VIEWER");
        long ideaId = createPublishedIdea(creatorToken);

        mockMvc.perform(post("/api/ideas/" + ideaId + "/reviews")
                        .header("Authorization", "Bearer " + reviewer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rating":4,"comment":"First reviewer comment"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/ideas/" + ideaId + "/reviews")
                        .header("Authorization", "Bearer " + reviewer2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rating":3,"comment":"Second reviewer comment"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/ideas/" + ideaId + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void addReview_invalidRating_returns400() throws Exception {
        String creatorToken  = registerAndGetToken("creator5@reviews.com", "CREATOR");
        String reviewerToken = registerAndGetToken("reviewer5@reviews.com", "VIEWER");
        long ideaId = createPublishedIdea(creatorToken);

        String body = """
                {"rating":6,"comment":"Rating out of range"}
                """;

        mockMvc.perform(post("/api/ideas/" + ideaId + "/reviews")
                        .header("Authorization", "Bearer " + reviewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }
}
