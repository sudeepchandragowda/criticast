package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.CharacterDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CharacterExtractionService {

    private final IdeaRepository ideaRepository;
    private final AiClient aiClient;
    private final ObjectMapper objectMapper;

    public CharacterExtractionService(IdeaRepository ideaRepository, AiClient aiClient) {
        this.ideaRepository = ideaRepository;
        this.aiClient = aiClient;
        this.objectMapper = new ObjectMapper();
    }

    @Transactional
    public List<CharacterDto> generate(Long ideaId) {
        if (!aiClient.isConfigured()) {
            throw new BadRequestException("AI service is not configured.");
        }

        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));

        if (idea.getStatus().name().equals("DRAFT")) {
            throw new BadRequestException("Publish your idea before extracting characters.");
        }

        String category = idea.getCategory().name();
        if (category.equals("BUSINESS") || category.equals("PRODUCT")) {
            throw new BadRequestException("Character extraction is only available for Story, Content, and Creative ideas.");
        }

        String title = idea.getTitle();
        String genre = idea.getGenre() != null ? idea.getGenre().name() : "";
        String description = idea.getDescription()
                .replaceAll("<[^>]+>", " ")
                .replaceAll("\\s+", " ")
                .trim();

        String prompt = buildPrompt(title, genre, description);
        String raw = aiClient.call(prompt, 1500);
        String cleanJson = extractJsonArray(raw);

        try {
            List<CharacterDto> characters = objectMapper.readValue(cleanJson, new TypeReference<>() {});
            String stored = objectMapper.writeValueAsString(characters);
            idea.setCharactersJson(stored);
            idea.setCharactersGeneratedAt(LocalDateTime.now());
            ideaRepository.save(idea);
            return characters;
        } catch (Exception e) {
            throw new RuntimeException("AI returned invalid character data. Please try again.");
        }
    }

    @Transactional(readOnly = true)
    public List<CharacterDto> get(Long ideaId) {
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));

        if (idea.getCharactersJson() == null) {
            throw new NotFoundException("No characters extracted yet.");
        }

        try {
            return objectMapper.readValue(idea.getCharactersJson(), new TypeReference<>() {});
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse stored character data.");
        }
    }

    private String buildPrompt(String title, String genre, String description) {
        return """
                You are a story analyst. Extract the main characters from this story or creative idea.

                TITLE: %s
                GENRE: %s
                STORY: %s

                Return ONLY a valid JSON array — no markdown, no explanation, no extra text:
                [
                  {
                    "name": "Character name or title",
                    "role": "Protagonist / Antagonist / Supporting Character / Narrator / etc",
                    "description": "2-3 sentences: who they are, what drives them, their inner conflict",
                    "traits": ["trait1", "trait2", "trait3", "trait4"],
                    "keyScene": "One specific scene or moment that best reveals this character",
                    "arc": "Their transformation, journey, or fate — one sentence"
                  }
                ]

                Rules:
                - Extract 2 to 5 main characters only — fewer if the story has fewer
                - Only characters who actually appear — never invent
                - traits: array of exactly 3 to 5 single words or short phrases
                - All fields must be strings except traits which is a string array
                - Return ONLY the JSON array, no other text before or after
                """.formatted(title, genre, description);
    }

    private String extractJsonArray(String raw) {
        String json = raw.trim();
        if (json.startsWith("```")) {
            json = json.replaceAll("^```[a-z]*\\n?", "").replaceAll("```$", "").trim();
        }
        int start = json.indexOf('[');
        int end   = json.lastIndexOf(']');
        if (start >= 0 && end > start) {
            json = json.substring(start, end + 1);
        }
        return json;
    }
}
