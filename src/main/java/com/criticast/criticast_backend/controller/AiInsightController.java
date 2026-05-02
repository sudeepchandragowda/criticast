package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.AiInsightResponseDto;
import com.criticast.criticast_backend.service.AiInsightService;
import com.criticast.criticast_backend.service.AiUsageService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ideas/{ideaId}/insights")
public class AiInsightController {

    private final AiInsightService aiInsightService;
    private final AiUsageService   usageService;

    public AiInsightController(AiInsightService aiInsightService, AiUsageService usageService) {
        this.aiInsightService = aiInsightService;
        this.usageService     = usageService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SCOUT', 'ADMIN')")
    public ResponseEntity<AiInsightResponseDto> generateInsights(@PathVariable Long ideaId,
                                                                  Authentication auth) {
        usageService.checkAndIncrement(auth.getName(), "AI_INSIGHTS");
        return ResponseEntity.ok(aiInsightService.generateInsights(ideaId));
    }

    // Retrieve the latest cached AI insights for this idea.
    @GetMapping
    public ResponseEntity<AiInsightResponseDto> getInsights(@PathVariable Long ideaId) {
        return ResponseEntity.ok(aiInsightService.getInsights(ideaId));
    }
}
