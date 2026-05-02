package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.AssistRequestDto;
import com.criticast.criticast_backend.dto.AssistResponseDto;
import com.criticast.criticast_backend.service.AiClient;
import com.criticast.criticast_backend.service.AiWritingAssistantService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiAssistController {

    private final AiWritingAssistantService assistService;
    private final AiClient aiClient;

    public AiAssistController(AiWritingAssistantService assistService, AiClient aiClient) {
        this.assistService = assistService;
        this.aiClient = aiClient;
    }

    @PostMapping("/assist")
    public ResponseEntity<AssistResponseDto> assist(@Valid @RequestBody AssistRequestDto req) {
        return ResponseEntity.ok(assistService.polish(req));
    }

    @PostMapping("/transcribe")
    public ResponseEntity<Map<String, String>> transcribe(@RequestParam("file") MultipartFile file) {
        String text = aiClient.transcribe(file);
        return ResponseEntity.ok(Map.of("text", text));
    }
}
