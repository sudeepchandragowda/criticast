package com.criticast.criticast_backend.dto;

import java.time.LocalDateTime;

public record NotificationDto(
        Long id,
        String type,
        String message,
        Long ideaId,
        Long actorId,
        boolean read,
        LocalDateTime createdAt
) {}
