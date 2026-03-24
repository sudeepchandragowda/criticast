package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.CreateReviewDto;
import com.criticast.criticast_backend.dto.ReviewResponseDto;
import com.criticast.criticast_backend.entity.Review;
import com.criticast.criticast_backend.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // Any authenticated user can submit/update a review (self-review is blocked in service)
    @PostMapping
    public ResponseEntity<ReviewResponseDto> addReview(
            @Valid @RequestBody CreateReviewDto dto,
            Authentication auth
    ) {
        Review saved = reviewService.addOrUpdateReview(
                dto.getIdeaId(),
                auth.getName(),
                dto.getRating(),
                dto.getComment()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(saved));
    }

    @GetMapping("/idea/{ideaId}")
    public ResponseEntity<Page<ReviewResponseDto>> getReviewsByIdea(
            @PathVariable Long ideaId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(reviewService.getReviewsByIdeaId(ideaId, page, size).map(this::toDto));
    }

    @GetMapping("/reviewer/{reviewerId}")
    public ResponseEntity<Page<ReviewResponseDto>> getReviewsByReviewer(
            @PathVariable Long reviewerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(reviewService.getReviewsByReviewerId(reviewerId, page, size).map(this::toDto));
    }

    private ReviewResponseDto toDto(Review review) {
        return new ReviewResponseDto(
                review.getId(),
                review.getRating(),
                review.getComment(),
                review.getIdea().getId(),
                review.getReviewer() != null ? review.getReviewer().getId() : null,
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }
}
