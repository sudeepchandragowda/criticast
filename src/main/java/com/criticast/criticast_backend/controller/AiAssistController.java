package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.AssistRequestDto;
import com.criticast.criticast_backend.dto.AssistResponseDto;
import com.criticast.criticast_backend.service.AiWritingAssistantService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
public class AiAssistController {

    private final AiWritingAssistantService assistService;

    public AiAssistController(AiWritingAssistantService assistService) {
        this.assistService = assistService;
    }

    @PostMapping("/assist")
    public ResponseEntity<AssistResponseDto> assist(@Valid @RequestBody AssistRequestDto req) {
        return ResponseEntity.ok(assistService.polish(req));
    }
}
