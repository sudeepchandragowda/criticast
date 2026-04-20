package com.criticast.criticast_backend.dto;

import java.time.LocalDateTime;

public record VisualPitchResponseDto(
        Long ideaId,
        String slidesJson,
        LocalDateTime generatedAt
) {}
