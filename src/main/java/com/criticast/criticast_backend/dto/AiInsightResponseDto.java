package com.criticast.criticast_backend.dto;

import java.time.LocalDateTime;

public record AiInsightResponseDto(
        Long ideaId,
        String summary,
        SentimentDto sentiment,
        java.util.List<String> keyThemes,
        String producerRecommendation,
        Integer strengthScore,    // 1–10 AI-generated score; null for insights generated before V19
        int reviewsAnalyzed,
        boolean isStale,          // true if new reviews arrived after last generation
        LocalDateTime generatedAt
) {
    public record SentimentDto(int positive, int neutral, int negative) {}
}
