package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.AiInsightResponseDto;
import com.criticast.criticast_backend.entity.AiInsight;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.Review;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.AiInsightRepository;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.ReviewRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class AiInsightService {

    private final IdeaRepository ideaRepository;
    private final ReviewRepository reviewRepository;
    private final AiInsightRepository aiInsightRepository;
    private final AiClient aiClient;
    private final ObjectMapper objectMapper;

    public AiInsightService(IdeaRepository ideaRepository,
                            ReviewRepository reviewRepository,
                            AiInsightRepository aiInsightRepository,
                            AiClient aiClient) {
        this.ideaRepository = ideaRepository;
        this.reviewRepository = reviewRepository;
        this.aiInsightRepository = aiInsightRepository;
        this.aiClient = aiClient;
        this.objectMapper = new ObjectMapper();
    }

    static final int GATE_MIN_REVIEWS = 5;
    static final int GATE_MIN_VIEWS   = 50;

    @Transactional
    public AiInsightResponseDto generateInsights(Long ideaId) {
        if (!aiClient.isConfigured()) {
            throw new BadRequestException("AI service is not configured. Set GROQ_API_KEY environment variable.");
        }

        Idea idea = ideaRepository.findWithCreatorById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));

        if (idea.getTotalReviews() < GATE_MIN_REVIEWS || idea.getViewCount() < GATE_MIN_VIEWS) {
            throw new BadRequestException(
                    "AI Insights unlock at " + GATE_MIN_REVIEWS + " reviews and " + GATE_MIN_VIEWS + " views. " +
                    "This idea has " + idea.getTotalReviews() + " review(s) and " + idea.getViewCount() + " view(s).");
        }

        List<Review> reviews = reviewRepository.findByIdea_Id(ideaId);
        if (reviews.isEmpty()) {
            throw new BadRequestException("This idea has no reviews to analyze yet");
        }

        String prompt = buildPrompt(idea, reviews);
        String rawResponse = aiClient.call(prompt, 1024);
        AiInsight insight = parseAndSave(idea, reviews.size(), rawResponse);

        return toDto(insight, idea);
    }

    @Transactional(readOnly = true)
    public AiInsightResponseDto getInsights(Long ideaId) {
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));

        Optional<AiInsight> insightOpt = aiInsightRepository.findByIdeaId(ideaId);
        if (insightOpt.isEmpty()) {
            // Return gate status so frontend can render a progress indicator
            return gateOnlyDto(ideaId, idea);
        }

        return toDto(insightOpt.get(), idea);
    }

    // --- private helpers ---

    private String buildPrompt(Idea idea, List<Review> reviews) {
        StringBuilder sb = new StringBuilder();
        sb.append("Analyze the following user reviews for a creative content idea.\n\n");
        sb.append("IDEA TITLE: ").append(idea.getTitle()).append("\n");
        sb.append("GENRE: ").append(idea.getGenre().name()).append("\n");
        sb.append("DESCRIPTION: ").append(idea.getDescription()).append("\n\n");
        sb.append("REVIEWS (").append(reviews.size()).append(" total):\n");

        for (int i = 0; i < reviews.size(); i++) {
            Review r = reviews.get(i);
            sb.append(i + 1).append(". Rating: ").append(r.getRating())
              .append("/5 — ").append(r.getComment()).append("\n");
        }

        sb.append("""

                Respond with ONLY a valid JSON object — no markdown, no extra text:
                {
                  "summary": "<2-3 sentences summarizing overall reviewer sentiment>",
                  "sentiment": {
                    "positive": <integer, % of reviews that are 4-5 stars>,
                    "neutral": <integer, % that are 3 stars>,
                    "negative": <integer, % that are 1-2 stars>
                  },
                  "keyThemes": ["<theme 1>", "<theme 2>", "<theme 3 (3–6 themes)>"],
                  "producerRecommendation": "<1-2 sentences on commercial viability based on reviews>",
                  "strengthScore": <integer 1–10: overall idea strength based on reviewer enthusiasm, originality, and commercial viability>
                }
                Rules: sentiment integers must sum to 100. keyThemes should be concise phrases. strengthScore must be an integer between 1 and 10 inclusive.
                """);

        return sb.toString();
    }

    @Transactional
    private AiInsight parseAndSave(Idea idea, int reviewCount, String rawJson) {
        try {
            // Strip markdown code blocks if Claude wraps the JSON
            String json = rawJson.trim();
            if (json.startsWith("```")) {
                json = json.replaceAll("^```[a-z]*\\n?", "").replaceAll("```$", "").trim();
            }

            JsonNode node = objectMapper.readTree(json);

            String summary = node.get("summary").asText();
            String sentimentJson = objectMapper.writeValueAsString(node.get("sentiment"));
            String keyThemesJson = objectMapper.writeValueAsString(node.get("keyThemes"));
            String producerRec = Optional.ofNullable(node.get("producerRecommendation"))
                    .map(JsonNode::asText).orElse("");
            Integer strengthScore = Optional.ofNullable(node.get("strengthScore"))
                    .map(n -> Math.min(10, Math.max(1, n.asInt()))).orElse(null);

            // Upsert — one insight per idea
            AiInsight insight = aiInsightRepository.findByIdeaId(idea.getId())
                    .orElse(new AiInsight());

            insight.setIdea(idea);
            insight.setSummary(summary);
            insight.setSentimentJson(sentimentJson);
            insight.setKeyThemesJson(keyThemesJson);
            insight.setProducerRecommendation(producerRec);
            insight.setStrengthScore(strengthScore);
            insight.setReviewsCountAtGeneration(reviewCount);
            insight.setGeneratedAt(LocalDateTime.now());

            return aiInsightRepository.save(insight);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse AI response: " + e.getMessage(), e);
        }
    }

    private AiInsightResponseDto gateOnlyDto(Long ideaId, Idea idea) {
        boolean unlocked = idea.getTotalReviews() >= GATE_MIN_REVIEWS && idea.getViewCount() >= GATE_MIN_VIEWS;
        return new AiInsightResponseDto(
                ideaId, null, null, null, null, null, 0, false, null,
                unlocked, idea.getTotalReviews(), idea.getViewCount(),
                GATE_MIN_REVIEWS, GATE_MIN_VIEWS);
    }

    private AiInsightResponseDto toDto(AiInsight insight, Idea idea) {
        try {
            JsonNode sentimentNode = objectMapper.readTree(insight.getSentimentJson());
            JsonNode themesNode = objectMapper.readTree(insight.getKeyThemesJson());

            AiInsightResponseDto.SentimentDto sentiment = new AiInsightResponseDto.SentimentDto(
                    sentimentNode.path("positive").asInt(),
                    sentimentNode.path("neutral").asInt(),
                    sentimentNode.path("negative").asInt()
            );

            List<String> themes = new ArrayList<>();
            themesNode.forEach(n -> themes.add(n.asText()));

            boolean isStale = idea.getTotalReviews() > insight.getReviewsCountAtGeneration();
            boolean unlocked = idea.getTotalReviews() >= GATE_MIN_REVIEWS && idea.getViewCount() >= GATE_MIN_VIEWS;

            return new AiInsightResponseDto(
                    insight.getIdea().getId(),
                    insight.getSummary(),
                    sentiment,
                    themes,
                    insight.getProducerRecommendation(),
                    insight.getStrengthScore(),
                    insight.getReviewsCountAtGeneration(),
                    isStale,
                    insight.getGeneratedAt(),
                    unlocked,
                    idea.getTotalReviews(),
                    idea.getViewCount(),
                    GATE_MIN_REVIEWS,
                    GATE_MIN_VIEWS
            );
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize insight data", e);
        }
    }
}
