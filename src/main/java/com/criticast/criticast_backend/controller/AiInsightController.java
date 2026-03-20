package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.AiInsightResponseDto;
import com.criticast.criticast_backend.service.AiInsightService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ideas/{ideaId}/insights")
public class AiInsightController {

    private final AiInsightService aiInsightService;

    public AiInsightController(AiInsightService aiInsightService) {
        this.aiInsightService = aiInsightService;
    }

    // Only producers and admins can trigger AI analysis (it costs money)
    @PostMapping
    @PreAuthorize("hasAnyRole('PRODUCER', 'ADMIN')")
    public ResponseEntity<AiInsightResponseDto> generateInsights(@PathVariable Long ideaId) {
        return ResponseEntity.ok(aiInsightService.generateInsights(ideaId));
    }

    // Retrieve the latest cached AI insights for this idea.
    @GetMapping
    public ResponseEntity<AiInsightResponseDto> getInsights(@PathVariable Long ideaId) {
        return ResponseEntity.ok(aiInsightService.getInsights(ideaId));
    }
}
