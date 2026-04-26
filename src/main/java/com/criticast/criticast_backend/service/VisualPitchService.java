package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.VisualPitchResponseDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.enums.IdeaCategory;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class VisualPitchService {

    private final IdeaRepository ideaRepository;
    private final AiClient aiClient;
    private final ObjectMapper objectMapper;

    public VisualPitchService(IdeaRepository ideaRepository, AiClient aiClient) {
        this.ideaRepository = ideaRepository;
        this.aiClient = aiClient;
        this.objectMapper = new ObjectMapper();
    }

    @Transactional
    public VisualPitchResponseDto generate(Long ideaId) {
        if (!aiClient.isConfigured()) {
            throw new BadRequestException("AI service is not configured.");
        }

        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));

        if (idea.getStatus().name().equals("DRAFT")) {
            throw new BadRequestException("Publish your idea before generating a visual pitch.");
        }

        String prompt = buildPrompt(idea);
        String rawResponse = aiClient.call(prompt, 1024);
        String cleanJson = extractJson(rawResponse);

        // Validate it parses correctly before saving
        try {
            objectMapper.readTree(cleanJson);
        } catch (Exception e) {
            throw new RuntimeException("AI returned invalid JSON for visual pitch.");
        }

        idea.setVisualPitchJson(cleanJson);
        idea.setVisualPitchGeneratedAt(LocalDateTime.now());
        ideaRepository.save(idea);

        return new VisualPitchResponseDto(ideaId, cleanJson, idea.getVisualPitchGeneratedAt());
    }

    @Transactional(readOnly = true)
    public VisualPitchResponseDto get(Long ideaId) {
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));

        if (idea.getVisualPitchJson() == null) {
            throw new NotFoundException("No visual pitch generated yet. POST to /api/ideas/" + ideaId + "/visual-pitch to generate.");
        }

        return new VisualPitchResponseDto(ideaId, idea.getVisualPitchJson(), idea.getVisualPitchGeneratedAt());
    }

    // --- private helpers ---

    private String buildPrompt(Idea idea) {
        IdeaCategory category = idea.getCategory();
        String title = idea.getTitle();
        String description = idea.getDescription()
                .replaceAll("<[^>]+>", " ")  // strip HTML tags
                .replaceAll("\\s+", " ")
                .trim();
        String genre = idea.getGenre() != null ? idea.getGenre().name() : "";

        return switch (category) {
            case CONTENT -> buildContentPrompt(title, genre, description);
            case BUSINESS -> buildBusinessPrompt(title, description);
            case PRODUCT -> buildProductPrompt(title, description);
            case CREATIVE -> buildCreativePrompt(title, description);
            case STORY -> buildStoryPrompt(title, genre, description);
        };
    }

    private String buildContentPrompt(String title, String genre, String description) {
        return """
                You are a creative pitch consultant. Turn this content idea into a structured visual pitch deck.

                TITLE: %s
                GENRE: %s
                DESCRIPTION: %s

                Respond with ONLY a valid JSON object — no markdown, no extra text:
                {
                  "category": "CONTENT",
                  "slides": [
                    { "type": "title", "heading": "<the idea title>", "tagline": "<a compelling one-line hook — NOT the title again>" },
                    { "type": "logline", "text": "<one sentence that captures the full story arc — who, what, at stake>" },
                    { "type": "world", "title": "The World", "description": "<describe the setting, atmosphere, and tone in 2-3 sentences>" },
                    { "type": "character", "name": "<protagonist name or archetype>", "role": "Protagonist", "description": "<what drives them, what they want, what stands in their way>" },
                    { "type": "scene", "title": "<name of the pivotal scene>", "description": "<describe the most compelling scene or moment that hooks the audience>" },
                    { "type": "tone", "description": "<overall mood and style in 1-2 sentences>", "influences": ["<comparable title or filmmaker>", "<comparable title or filmmaker>"] },
                    { "type": "ask", "lookingFor": "<what the creator needs — co-writer, director, producer, funding>", "cta": "<direct call to action for a scout reading this>" }
                  ]
                }
                Rules: All fields must be strings. influences must be an array of exactly 2 strings. Do not include any explanation outside the JSON.
                """.formatted(title, genre, description);
    }

    private String buildBusinessPrompt(String title, String description) {
        return """
                You are a startup pitch consultant. Turn this business idea into a structured visual pitch deck.

                TITLE: %s
                DESCRIPTION: %s

                Respond with ONLY a valid JSON object — no markdown, no extra text:
                {
                  "category": "BUSINESS",
                  "slides": [
                    { "type": "title", "heading": "<the business name>", "tagline": "<a sharp one-line value proposition>" },
                    { "type": "problem", "title": "The Problem", "description": "<describe the pain point clearly and concisely in 2-3 sentences>" },
                    { "type": "solution", "title": "The Solution", "description": "<how this business solves the problem — be specific and concrete>" },
                    { "type": "market", "title": "Market Opportunity", "description": "<who is the target customer and how large is the opportunity>" },
                    { "type": "model", "title": "Business Model", "description": "<how it makes money — revenue streams, pricing, monetization>" },
                    { "type": "ask", "lookingFor": "<what the creator needs — investment, co-founder, partner, distribution>", "cta": "<direct call to action for a scout or investor reading this>" }
                  ]
                }
                Rules: All fields must be strings. Do not include any explanation outside the JSON.
                """.formatted(title, description);
    }

    private String buildProductPrompt(String title, String description) {
        return """
                You are a product pitch consultant. Turn this product idea into a structured visual pitch deck.

                TITLE: %s
                DESCRIPTION: %s

                Respond with ONLY a valid JSON object — no markdown, no extra text:
                {
                  "category": "PRODUCT",
                  "slides": [
                    { "type": "title", "heading": "<the product name>", "tagline": "<a sharp one-line description of what it does>" },
                    { "type": "problem", "title": "The Problem", "description": "<the specific user pain point this solves — make it relatable>" },
                    { "type": "solution", "title": "The Solution", "description": "<how the product solves it — what makes it different>" },
                    { "type": "steps", "title": "How It Works", "steps": ["<step 1 — how user gets started>", "<step 2 — core action>", "<step 3 — the outcome or value delivered>"] },
                    { "type": "user", "title": "Who It's For", "description": "<describe the target user — their context, behavior, and why they need this>" },
                    { "type": "ask", "lookingFor": "<what the creator needs — developers, investors, beta users, partners>", "cta": "<direct call to action for a scout or investor reading this>" }
                  ]
                }
                Rules: steps must be an array of exactly 3 strings. All other fields are strings. Do not include any explanation outside the JSON.
                """.formatted(title, description);
    }

    private String buildCreativePrompt(String title, String description) {
        return """
                You are a creative director. Turn this creative idea into a structured visual pitch deck.

                TITLE: %s
                DESCRIPTION: %s

                Respond with ONLY a valid JSON object — no markdown, no extra text:
                {
                  "category": "CREATIVE",
                  "slides": [
                    { "type": "title", "heading": "<the project title>", "tagline": "<a poetic or evocative one-line hook>" },
                    { "type": "concept", "title": "The Concept", "description": "<the central idea or theme — what this work is really about>" },
                    { "type": "aesthetic", "title": "Aesthetic & Tone", "description": "<describe the look, feel, and emotional register>", "keywords": ["<mood word>", "<style word>", "<texture word>"] },
                    { "type": "vision", "title": "The Vision", "description": "<the bigger picture — what the creator is trying to say or achieve with this work>" },
                    { "type": "ask", "lookingFor": "<what the creator needs — gallery representation, collaborators, funding, production>", "cta": "<direct call to action for a scout reading this>" }
                  ]
                }
                Rules: keywords must be an array of exactly 3 strings. All other fields are strings. Do not include any explanation outside the JSON.
                """.formatted(title, description);
    }

    private String buildStoryPrompt(String title, String genre, String description) {
        return """
                You are a literary pitch consultant. Turn this short story into a structured visual overview deck.

                TITLE: %s
                GENRE: %s
                STORY: %s

                Respond with ONLY a valid JSON object — no markdown, no extra text:
                {
                  "category": "STORY",
                  "slides": [
                    { "type": "title", "heading": "<the story title>", "tagline": "<a one-line hook or opening sentence that captures the story's essence>" },
                    { "type": "premise", "title": "The Premise", "genre": "<genre>", "description": "<2–3 sentences: who is the protagonist, what do they want, what stands in their way>" },
                    { "type": "themes", "title": "Themes & Tone", "themes": ["<theme 1>", "<theme 2>", "<theme 3>"], "tone": "<the emotional register — e.g. melancholic, darkly comic, tense>" },
                    { "type": "craft", "title": "The Craft", "voice": "<describe the narrative voice and prose style>", "hook": "<the most compelling aspect — what makes a reader stay>" },
                    { "type": "potential", "title": "Adaptation Potential", "description": "<why this story could translate to screen or anthology>", "cta": "<direct call to action for a scout or editor reading this>" }
                  ]
                }
                Rules: themes must be an array of exactly 3 strings. All other fields are strings. Do not include any explanation outside the JSON.
                """.formatted(title, genre, description);
    }

    private String extractJson(String raw) {
        String json = raw.trim();
        if (json.startsWith("```")) {
            json = json.replaceAll("^```[a-z]*\\n?", "").replaceAll("```$", "").trim();
        }
        return json;
    }
}
