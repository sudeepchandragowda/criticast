package com.criticast.criticast_backend.dto;

import java.time.LocalDateTime;

public record MessageDto(
        Long id,
        Long senderId,
        String senderName,
        String body,
        boolean read,
        LocalDateTime createdAt
) {}
