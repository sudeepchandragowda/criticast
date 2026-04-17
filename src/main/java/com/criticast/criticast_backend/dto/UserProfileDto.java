package com.criticast.criticast_backend.dto;

import java.time.LocalDateTime;

public record UserProfileDto(
        Long id,
        String name,
        String role,
        String bio,
        String websiteUrl,
        String youtubeUrl,
        String instagramUrl,
        String facebookUrl,
        String xUrl,
        long followerCount,
        long followingCount,
        LocalDateTime joinedAt,
        boolean hasAvatar,
        String skills
) {}
