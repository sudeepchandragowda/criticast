package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.AssistRequestDto;
import com.criticast.criticast_backend.dto.AssistResponseDto;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class AiWritingAssistantService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${anthropic.api.key:}")
    private String apiKey;

    @Value("${anthropic.model:claude-sonnet-4-6}")
    private String model;

    public AiWritingAssistantService() {
        this.restClient = RestClient.create();
        this.objectMapper = new ObjectMapper();
    }

    public AssistResponseDto polish(AssistRequestDto req) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new BadRequestException("AI service is not configured.");
        }

        String prompt = buildPrompt(req.getTitle(), req.getGenre(), req.getContent());
        String improved = callClaude(prompt);
        return new AssistResponseDto(improved);
    }

    private String buildPrompt(String title, String genre, String content) {
        return """
                You are a creative writing coach helping pitch ideas on Criticast — a platform for \
                creative content such as short films, AI videos, web series, ad concepts, and short stories.

                The creator is pitching a %s idea titled "%s".

                Here is their draft in HTML format:
                %s

                Polish this pitch to make it more compelling, vivid, and engaging. Improve the writing \
                quality, flow, and impact while:
                - Keeping the author's original ideas and creative vision intact
                - Maintaining or enhancing the HTML structure (preserve all tags, headings, lists, etc.)
                - Making it sound confident and professional
                - Keeping it concise — do not pad with filler

                Return ONLY the improved HTML. No preamble, no explanation, no markdown code fences.
                """.formatted(genre, title, content);
    }

    private String callClaude(String userPrompt) {
        Map<String, Object> body = Map.of(
                "model", model,
                "max_tokens", 2048,
                "messages", List.of(Map.of("role", "user", "content", userPrompt))
        );

        try {
            String responseBody = restClient.post()
                    .uri("https://api.anthropic.com/v1/messages")
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", "2023-06-01")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(responseBody);
            String text = root.get("content").get(0).get("text").asText().trim();

            // Strip markdown code fences if Claude wraps the response
            if (text.startsWith("```")) {
                text = text.replaceAll("^```[a-z]*\\n?", "").replaceAll("```$", "").trim();
            }

            return text;
        } catch (Exception e) {
            throw new RuntimeException("Failed to get response from AI service: " + e.getMessage(), e);
        }
    }
}
