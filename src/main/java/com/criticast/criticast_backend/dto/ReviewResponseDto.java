package com.criticast.criticast_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class ReviewResponseDto {
    private Long id;
    private Long ideaId;
    private int rating;
    private String comment;
    private LocalDateTime createdAt;
}
