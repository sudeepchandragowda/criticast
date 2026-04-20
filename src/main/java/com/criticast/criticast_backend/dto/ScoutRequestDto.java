package com.criticast.criticast_backend.dto;

import java.time.LocalDateTime;

public record ScoutRequestDto(
        Long id,
        Long userId,
        String userName,
        String userEmail,
        String message,
        String status,
        LocalDateTime createdAt,
        LocalDateTime reviewedAt
) {}
