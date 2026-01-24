package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.CreateReviewDto;
import com.criticast.criticast_backend.dto.ReviewResponseDto;
import com.criticast.criticast_backend.entity.Review;
import com.criticast.criticast_backend.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping
    public ResponseEntity<ReviewResponseDto> addReview(@Valid @RequestBody CreateReviewDto dto) {
        Review saved = reviewService.addOrUpdateReview(
                dto.getIdeaId(),
                dto.getReviewerId(),
                dto.getRating(),
                dto.getComment()
        );
        return ResponseEntity.ok(toDto(saved));
    }

    private ReviewResponseDto toDto(Review review) {
        return new ReviewResponseDto(
                review.getId(),
                review.getRating(),
                review.getComment(),
                review.getIdea().getId(),
                review.getReviewer() != null ? review.getReviewer().getId() : null,
                review.getCreatedAt()
        );
    }
}
