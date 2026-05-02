package com.criticast.criticast_backend.dto;

import java.time.LocalDateTime;

public record AiInsightResponseDto(
        Long ideaId,
        String summary,
        SentimentDto sentiment,
        java.util.List<String> keyThemes,
        String producerRecommendation,
        Integer strengthScore,
        int reviewsAnalyzed,
        boolean isStale,
        LocalDateTime generatedAt,
        // Gate progress — always present so the frontend can render a progress indicator
        boolean gateUnlocked,
        int currentReviews,
        int currentViews,
        int requiredReviews,
        int requiredViews
) {
    public record SentimentDto(int positive, int neutral, int negative) {}
}
