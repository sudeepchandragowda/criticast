package com.criticast.criticast_backend.dto;

import java.time.LocalDateTime;

public record StorySessionDto(
    Long id,
    String role,
    String content,
    LocalDateTime createdAt
) {}
