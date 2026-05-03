package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.IdeaResponseDto;
import com.criticast.criticast_backend.dto.RecommendationDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.Review;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.entity.enums.IdeaGenre;
import com.criticast.criticast_backend.entity.enums.IdeaStatus;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.ReviewRepository;
import com.criticast.criticast_backend.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AiRecommendationService {

    private static final int MAX_CANDIDATES = 20;
    private static final int MAX_HISTORY    = 10;
    private static final int TOP_GENRES     = 3;

    private final IdeaRepository   ideaRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository   userRepository;
    private final AiClient         aiClient;
    private final ObjectMapper     objectMapper;

    public AiRecommendationService(IdeaRepository ideaRepository,
                                   ReviewRepository reviewRepository,
                                   UserRepository userRepository,
                                   AiClient aiClient) {
        this.ideaRepository   = ideaRepository;
        this.reviewRepository = reviewRepository;
        this.userRepository   = userRepository;
        this.aiClient         = aiClient;
        this.objectMapper     = new ObjectMapper();
    }

    @Transactional(readOnly = true)
    public List<RecommendationDto> getRecommendations(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found"));

        List<IdeaGenre> preferredGenres = reviewRepository
                .findTopGenresByReviewer(user.getId(), PageRequest.of(0, TOP_GENRES));

        List<Idea> candidates = preferredGenres.isEmpty()
                ? ideaRepository.findTopUnreviewedIdeas(
                        IdeaStatus.PUBLISHED, user.getId(), PageRequest.of(0, MAX_CANDIDATES)).getContent()
                : ideaRepository.findRecommendedIdeas(
                        IdeaStatus.PUBLISHED, preferredGenres, user.getId(), PageRequest.of(0, MAX_CANDIDATES)).getContent();

        if (candidates.isEmpty()) {
            return List.of();
        }

        // No API key — return DB-ordered results with a generic reason
        if (!aiClient.isConfigured()) {
            return fallback(candidates);
        }

        List<Review> recentReviews = reviewRepository
                .findByReviewerIdOrderByCreatedAtDesc(user.getId(), PageRequest.of(0, MAX_HISTORY))
                .getContent();

        try {
            String prompt  = buildPrompt(candidates, recentReviews);
            String rawJson = aiClient.call(prompt, 1024);
            return parseRanking(rawJson, candidates);
        } catch (Exception e) {
            // Claude unavailable or parse error — degrade gracefully
            return fallback(candidates);
        }
    }

    // --- private helpers ---

    private String buildPrompt(List<Idea> candidates, List<Review> history) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a recommendation engine for a creative content platform.\n\n");

        sb.append("USER'S REVIEW HISTORY (taste profile):\n");
        if (history.isEmpty()) {
            sb.append("No reviews yet — recommend based on overall quality.\n");
        } else {
            for (Review r : history) {
                sb.append("- \"").append(r.getIdea().getTitle()).append("\" (")
                  .append(r.getIdea().getGenre().name()).append("): ")
                  .append(r.getRating()).append("/5");
                if (r.getComment() != null && !r.getComment().isBlank()) {
                    sb.append(" — \"").append(r.getComment()).append("\"");
                }
                sb.append("\n");
            }
        }

        sb.append("\nCANDIDATE IDEAS (rank these for this user):\n");
        for (int i = 0; i < candidates.size(); i++) {
            Idea idea = candidates.get(i);
            sb.append("[").append(i + 1).append("] id=").append(idea.getId())
              .append(", title=\"").append(idea.getTitle()).append("\"")
              .append(", genre=").append(idea.getGenre().name())
              .append(", avgRating=").append(String.format("%.1f", idea.getAvgRating()))
              .append(", reviews=").append(idea.getTotalReviews())
              .append("\n    description: ").append(truncate(idea.getDescription(), 120))
              .append("\n");
        }

        sb.append("""

                Rank ALL candidate ideas for this specific user, best match first.
                For each, write a concise 1-sentence reason tailored to their taste profile.

                Respond with ONLY valid JSON — no markdown, no extra text:
                [
                  { "ideaId": <number>, "reason": "<1 sentence>" },
                  ...
                ]
                Include every candidate idea exactly once.
                """);

        return sb.toString();
    }

    private List<RecommendationDto> parseRanking(String rawJson, List<Idea> candidates) throws Exception {
        // Strip markdown fences if Claude wraps the response
        String json = rawJson.trim();
        if (json.startsWith("```")) {
            json = json.replaceAll("^```[a-z]*\\n?", "").replaceAll("```$", "").trim();
        }

        JsonNode array = objectMapper.readTree(json);

        // Build a lookup map from id → Idea
        Map<Long, Idea> byId = new java.util.HashMap<>();
        for (Idea idea : candidates) byId.put(idea.getId(), idea);

        List<RecommendationDto> result = new ArrayList<>();
        for (JsonNode item : array) {
            long ideaId = item.get("ideaId").asLong();
            String reason = item.get("reason").asText();
            Idea idea = byId.get(ideaId);
            if (idea != null) {
                result.add(new RecommendationDto(toDto(idea), reason));
            }
        }

        // Append any candidates Claude omitted (shouldn't happen, but be safe)
        java.util.Set<Long> seen = new java.util.HashSet<>();
        result.forEach(r -> seen.add(r.getIdea().getId()));
        for (Idea idea : candidates) {
            if (!seen.contains(idea.getId())) {
                result.add(new RecommendationDto(toDto(idea), "Highly rated in your preferred genres."));
            }
        }

        return result;
    }

    private List<RecommendationDto> fallback(List<Idea> candidates) {
        List<RecommendationDto> result = new ArrayList<>();
        for (Idea idea : candidates) {
            result.add(new RecommendationDto(toDto(idea), "Highly rated in your preferred genres."));
        }
        return result;
    }

    private IdeaResponseDto toDto(Idea idea) {
        return new IdeaResponseDto(
                idea.getId(),
                idea.getTitle(),
                idea.getDescription(),
                idea.getCategory().name(),
                idea.getGenre().name(),
                idea.getStatus().name(),
                idea.getCreator().getId(),
                idea.getCreator().getName(),
                idea.getCreatedAt(),
                idea.getUpdatedAt(),
                idea.getTotalReviews(),
                idea.getAvgRating(),
                idea.getScriptUrl(),
                idea.getVideoUrl(), false,
                idea.getViewCount(), 0, 0, idea.getWordCount(),
                idea.getCritiScore(), idea.getCritiScoreLabel()
        );
    }

    private String truncate(String text, int maxLen) {
        if (text == null || text.length() <= maxLen) return text;
        return text.substring(0, maxLen) + "…";
    }
}
