package com.criticast.criticast_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class IdeaResponseDto {
    private Long id;
    private String title;
    private String description;
    private String category;
    private String genre;
    private String status;
    private Long creatorId;
    private String creatorName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private int totalReviews;
    private double avgRating;
    private String scriptUrl;
    private String videoUrl;
    private boolean truncated;
    private int viewCount;
    private int shortlistCount;
    private int collaborationCount;
    private int wordCount;
    private Double critiScore;
    private String critiScoreLabel;
}