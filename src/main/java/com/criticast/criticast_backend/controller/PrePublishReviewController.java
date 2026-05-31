package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.PrePublishReviewDto;
import com.criticast.criticast_backend.service.AiUsageService;
import com.criticast.criticast_backend.service.PrePublishReviewService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ideas/{ideaId}/pre-publish-review")
public class PrePublishReviewController {

    private final PrePublishReviewService reviewService;
    private final AiUsageService usageService;

    public PrePublishReviewController(PrePublishReviewService reviewService, AiUsageService usageService) {
        this.reviewService = reviewService;
        this.usageService  = usageService;
    }

    @PostMapping
    public ResponseEntity<PrePublishReviewDto> generate(
            @PathVariable Long ideaId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        usageService.checkAndIncrement(userDetails.getUsername(), "PRE_PUBLISH_REVIEW");
        return ResponseEntity.ok(reviewService.generate(ideaId, userDetails.getUsername()));
    }

    @GetMapping
    public ResponseEntity<PrePublishReviewDto> get(@PathVariable Long ideaId) {
        return ResponseEntity.ok(reviewService.get(ideaId));
    }
}
