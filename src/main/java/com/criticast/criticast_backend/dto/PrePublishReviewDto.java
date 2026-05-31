package com.criticast.criticast_backend.dto;

import java.util.List;

public record PrePublishReviewDto(
    String predictedScoreRange,
    List<String> strengths,
    List<String> improvements,
    String scoutPotential,
    String scoutPotentialReason,
    String comparisonNote
) {}
