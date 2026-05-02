package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.exception.BadRequestException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * Shared AI client — calls Groq API (OpenAI-compatible).
 * Injected by all AI services instead of each having its own HTTP call.
 */
@Service
public class AiClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${groq.api.key:}")
    private String apiKey;

    @Value("${groq.model:llama-3.3-70b-versatile}")
    private String model;

    public AiClient() {
        this.restClient = RestClient.create();
        this.objectMapper = new ObjectMapper();
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    /**
     * Sends a prompt to Groq and returns the text response.
     *
     * @param prompt    The full prompt string
     * @param maxTokens Max output tokens
     * @return Raw text response from the model
     */
    public String call(String prompt, int maxTokens) {
        if (!isConfigured()) {
            throw new BadRequestException("AI service is not configured. Set GROQ_API_KEY environment variable.");
        }

        Map<String, Object> body = Map.of(
                "model", model,
                "max_tokens", maxTokens,
                "messages", List.of(Map.of("role", "user", "content", prompt))
        );

        try {
            String responseBody = restClient.post()
                    .uri("https://api.groq.com/openai/v1/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(responseBody);
            return root.get("choices").get(0).get("message").get("content").asText();
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("AI service call failed: " + e.getMessage(), e);
        }
    }

    /**
     * Chat completion with system prompt + conversation history.
     *
     * @param systemPrompt  Sets the AI persona and context
     * @param history       Prior turns: [{role:"user"|"assistant", content:"..."}]
     * @param userMessage   The latest user message
     * @param maxTokens     Max output tokens
     */
    public String chat(String systemPrompt, List<Map<String, String>> history, String userMessage, int maxTokens) {
        if (!isConfigured()) {
            throw new BadRequestException("AI service is not configured. Set GROQ_API_KEY environment variable.");
        }

        List<Map<String, Object>> messages = new java.util.ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        for (Map<String, String> h : history) messages.add(Map.of("role", h.get("role"), "content", h.get("content")));
        messages.add(Map.of("role", "user", "content", userMessage));

        Map<String, Object> body = Map.of("model", model, "max_tokens", maxTokens, "messages", messages);

        try {
            String responseBody = restClient.post()
                    .uri("https://api.groq.com/openai/v1/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(responseBody);
            return root.get("choices").get(0).get("message").get("content").asText();
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("AI chat failed: " + e.getMessage(), e);
        }
    }

    /**
     * Transcribes audio via Groq Whisper API.
     *
     * @param audioFile The uploaded audio file (m4a, mp3, wav, etc.)
     * @return Transcribed text
     */
    public String transcribe(MultipartFile audioFile) {
        if (!isConfigured()) {
            throw new BadRequestException("AI service is not configured. Set GROQ_API_KEY environment variable.");
        }
        try {
            byte[] bytes = audioFile.getBytes();
            String filename = audioFile.getOriginalFilename() != null ? audioFile.getOriginalFilename() : "audio.m4a";

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new ByteArrayResource(bytes) {
                @Override public String getFilename() { return filename; }
            });
            body.add("model", "whisper-large-v3-turbo");
            body.add("response_format", "json");

            String response = restClient.post()
                    .uri("https://api.groq.com/openai/v1/audio/transcriptions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(response);
            return root.get("text").asText();
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Transcription failed: " + e.getMessage(), e);
        }
    }
}
