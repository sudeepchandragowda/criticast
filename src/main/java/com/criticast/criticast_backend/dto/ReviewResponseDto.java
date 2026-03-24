package com.criticast.criticast_backend.dto;

import java.time.LocalDateTime;

public record ReviewResponseDto(
        Long id,
        int rating,
        String comment,
        Long ideaId,
        Long reviewerId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}

