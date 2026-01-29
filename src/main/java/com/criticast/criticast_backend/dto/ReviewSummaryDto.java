package com.criticast.criticast_backend.dto;

public record ReviewSummaryDto(Long ideaId,
                               int totalReviews,
                               double avgRating) {
}
