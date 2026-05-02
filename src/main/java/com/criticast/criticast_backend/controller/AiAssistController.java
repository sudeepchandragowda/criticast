package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.AssistRequestDto;
import com.criticast.criticast_backend.dto.AssistResponseDto;
import com.criticast.criticast_backend.dto.StoryChatRequest;
import com.criticast.criticast_backend.service.AiClient;
import com.criticast.criticast_backend.service.AiUsageService;
import com.criticast.criticast_backend.service.AiWritingAssistantService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiAssistController {

    private final AiWritingAssistantService assistService;
    private final AiClient                  aiClient;
    private final AiUsageService            usageService;

    public AiAssistController(AiWritingAssistantService assistService,
                               AiClient aiClient,
                               AiUsageService usageService) {
        this.assistService = assistService;
        this.aiClient      = aiClient;
        this.usageService  = usageService;
    }

    @PostMapping("/assist")
    public ResponseEntity<AssistResponseDto> assist(@Valid @RequestBody AssistRequestDto req,
                                                    Authentication auth) {
        usageService.checkAndIncrement(auth.getName(), "AI_POLISH");
        return ResponseEntity.ok(assistService.polish(req));
    }

    @PostMapping("/transcribe")
    public ResponseEntity<Map<String, String>> transcribe(@RequestParam("file") MultipartFile file,
                                                          Authentication auth) {
        String text = aiClient.transcribe(file);
        return ResponseEntity.ok(Map.of("text", text));
    }

    @PostMapping("/story-chat")
    public ResponseEntity<Map<String, String>> storyChat(@RequestBody StoryChatRequest req,
                                                          Authentication auth) {
        usageService.checkAndIncrement(auth.getName(), "STORY_CHAT");

        String content = req.storyContent() != null && !req.storyContent().isBlank()
                ? req.storyContent().substring(0, Math.min(req.storyContent().length(), 2000))
                : "(not started yet)";

        String systemPrompt = """
                You are a knowledgeable research and creative assistant helping a short story writer.

                Story: "%s" (Genre: %s)
                Current draft: %s

                Your role:
                - Answer research questions accurately (history, science, culture, geography, etc.)
                - Help with plot direction, character decisions, and story structure
                - Flag if the writer seems to be going off-track from their genre or premise
                - Be encouraging but honest

                Keep every response concise — under 120 words. Be conversational, not formal.
                """.formatted(
                req.storyTitle() != null ? req.storyTitle() : "Untitled",
                req.genre()      != null ? req.genre()      : "General",
                content
        );

        List<Map<String, String>> history = req.history() != null
                ? req.history().stream().limit(10).toList()
                : List.of();

        String reply = aiClient.chat(systemPrompt, history, req.message(), 250);
        return ResponseEntity.ok(Map.of("reply", reply.trim()));
    }
}
