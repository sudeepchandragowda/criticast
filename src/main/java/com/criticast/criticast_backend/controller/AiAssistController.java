package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.AssistRequestDto;
import com.criticast.criticast_backend.dto.AssistResponseDto;
import com.criticast.criticast_backend.dto.PitchBuilderRequestDto;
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

    @PostMapping("/pitch-builder")
    public ResponseEntity<Map<String, String>> pitchBuilder(@RequestBody PitchBuilderRequestDto req,
                                                             Authentication auth) {
        usageService.checkAndIncrement(auth.getName(), "PITCH_BUILDER");
        return ResponseEntity.ok(assistService.buildPitch(req));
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
                You are a factual research assistant. Answer questions accurately with specific facts, \
                data, numbers, and context. Cover science, history, geography, culture, technology, \
                biology, physics — any domain.

                Background (for context only): The user is writing a story titled "%s" (Genre: %s). \
                Use this to calibrate how much technical depth is useful — but your job is to answer \
                research questions correctly, not to evaluate the story.

                Rules:
                - Lead with the direct answer, then explain
                - Use specific numbers, dates, names, and data — never be vague
                - If something is disputed or uncertain, say so clearly
                - 150–250 words per response
                """.formatted(
                req.storyTitle() != null ? req.storyTitle() : "Untitled",
                req.genre()      != null ? req.genre()      : "General"
        );

        List<Map<String, String>> history = req.history() != null
                ? req.history().stream().limit(20).toList()
                : List.of();

        String reply = aiClient.chat(systemPrompt, history, req.message(), 400);
        return ResponseEntity.ok(Map.of("reply", reply.trim()));
    }
}
