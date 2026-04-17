package com.criticast.criticast_backend.dto;

import java.time.LocalDateTime;

public record CollaboratorDto(
        Long userId,
        String name,
        String role,
        String skills,
        boolean hasAvatar,
        LocalDateTime createdAt
) {}
