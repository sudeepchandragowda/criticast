package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.PrePublishReviewDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.enums.IdeaCategory;
import com.criticast.criticast_backend.entity.enums.IdeaStatus;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PrePublishReviewService {

    private static final int MIN_WORD_COUNT = 300;

    private final IdeaRepository ideaRepository;
    private final AiClient aiClient;
    private final ObjectMapper objectMapper;

    public PrePublishReviewService(IdeaRepository ideaRepository, AiClient aiClient) {
        this.ideaRepository = ideaRepository;
        this.aiClient = aiClient;
        this.objectMapper = new ObjectMapper();
    }

    @Transactional
    public PrePublishReviewDto generate(Long ideaId, String requestingUserEmail) {
        if (!aiClient.isConfigured()) {
            throw new BadRequestException("AI service is not configured.");
        }

        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));

        if (!idea.getCreator().getEmail().equals(requestingUserEmail)) {
            throw new BadRequestException("Only the creator can request a pre-publish review.");
        }

        if (idea.getStatus() != IdeaStatus.DRAFT) {
            throw new BadRequestException("Pre-publish review is only available for draft ideas.");
        }

        IdeaCategory category = idea.getCategory();
        if (category != IdeaCategory.STORY && category != IdeaCategory.CONTENT) {
            throw new BadRequestException("Pre-publish review is only available for Story and Content ideas.");
        }

        if (idea.getWordCount() < MIN_WORD_COUNT) {
            throw new BadRequestException(
                "Write at least " + MIN_WORD_COUNT + " words to use pre-publish review. Current: " + idea.getWordCount() + " words.");
        }

        List<Idea> similar = idea.getGenre() != null
            ? ideaRepository.findTop10ByStatusAndCategoryAndGenreOrderByAvgRatingDesc(
                IdeaStatus.PUBLISHED, category, idea.getGenre())
            : ideaRepository.findTop10ByStatusAndCategoryOrderByAvgRatingDesc(
                IdeaStatus.PUBLISHED, category);

        String prompt = buildPrompt(idea, similar);
        String raw = aiClient.call(prompt, 1200);
        String cleanJson = extractJsonObject(raw);

        try {
            PrePublishReviewDto dto = objectMapper.readValue(cleanJson, PrePublishReviewDto.class);
            idea.setPrePublishReviewJson(objectMapper.writeValueAsString(dto));
            idea.setPrePublishReviewAt(LocalDateTime.now());
            ideaRepository.save(idea);
            return dto;
        } catch (Exception e) {
            throw new RuntimeException("AI returned invalid review data. Please try again.");
        }
    }

    @Transactional(readOnly = true)
    public PrePublishReviewDto get(Long ideaId) {
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));

        if (idea.getPrePublishReviewJson() == null) {
            throw new NotFoundException("No pre-publish review generated yet.");
        }

        try {
            return objectMapper.readValue(idea.getPrePublishReviewJson(), PrePublishReviewDto.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse stored review data.");
        }
    }

    private String buildPrompt(Idea idea, List<Idea> similar) {
        String title    = idea.getTitle();
        String category = idea.getCategory().name();
        String genre    = idea.getGenre() != null ? idea.getGenre().name().replace("_", " ") : "General";
        String content  = idea.getDescription()
                .replaceAll("<[^>]+>", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (content.length() > 4000) content = content.substring(0, 4000) + "...";

        StringBuilder ctx = new StringBuilder();
        if (similar.isEmpty()) {
            ctx.append("No similar works published yet on this platform.");
        } else {
            double avgRating = similar.stream().mapToDouble(Idea::getAvgRating).average().orElse(0.0);
            ctx.append(String.format("Published works in this genre: %d%n", similar.size()));
            ctx.append(String.format("Platform average rating for this genre: %.1f/5%n", avgRating));
            ctx.append("Top-rated examples:\n");
            similar.stream()
                .filter(i -> i.getTotalReviews() > 0)
                .limit(5)
                .forEach(i -> ctx.append(
                    String.format("  - \"%s\" (%.1f★, %d reviews)%n",
                        i.getTitle(), i.getAvgRating(), i.getTotalReviews())));
        }

        return """
                You are a pre-publication feedback AI for Criticast, a creative platform where stories and ideas are rated by a community of critics and discovered by industry Scouts.

                A creator has written a %s piece in the %s genre and wants honest feedback BEFORE publishing.
                Your job: predict how it will be received based on platform data, and give specific improvements.

                PLATFORM CONTEXT:
                %s

                DRAFT:
                Title: %s
                Word count: %d

                %s

                Respond in this EXACT JSON format only — no markdown, no explanation, no extra text:
                {
                  "predictedScoreRange": "3.5–4.2",
                  "strengths": ["specific strength 1", "specific strength 2", "specific strength 3"],
                  "improvements": ["actionable improvement 1", "actionable improvement 2", "actionable improvement 3"],
                  "scoutPotential": "High",
                  "scoutPotentialReason": "one sentence explaining scout potential",
                  "comparisonNote": "one or two sentences comparing this draft to similar published work on the platform"
                }

                Rules:
                - predictedScoreRange: a realistic X.X–X.X range (e.g. "3.2–3.8") calibrated against the platform context above
                - strengths: exactly 3 specific observations about what is already working well in this draft
                - improvements: exactly 3 specific, actionable things to fix or improve before publishing
                - scoutPotential: exactly one of "High", "Medium", or "Low"
                - Return ONLY the JSON object, nothing else before or after
                """.formatted(category, genre, ctx.toString(), title, idea.getWordCount(), content);
    }

    private String extractJsonObject(String raw) {
        String json = raw.trim();
        if (json.startsWith("```")) {
            json = json.replaceAll("^```[a-z]*\\n?", "").replaceAll("```$", "").trim();
        }
        int start = json.indexOf('{');
        int end   = json.lastIndexOf('}');
        if (start >= 0 && end > start) {
            json = json.substring(start, end + 1);
        }
        return json;
    }
}
