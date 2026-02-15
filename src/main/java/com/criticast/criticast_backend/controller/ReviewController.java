package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.CreateReviewDto;
import com.criticast.criticast_backend.dto.ReviewResponseDto;
import com.criticast.criticast_backend.entity.Review;
import com.criticast.criticast_backend.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;

import java.util.List;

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

    // ✅ GET /api/reviews/idea/1
    @GetMapping("/idea/{ideaId}")
    public ResponseEntity<Page<ReviewResponseDto>> getReviewsByIdea(
            @PathVariable Long ideaId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<ReviewResponseDto> result = reviewService
                .getReviewsByIdeaId(ideaId, page, size)
                .map(this::toDto);

        return ResponseEntity.ok(result);
    }


    // ✅ GET /api/reviews/reviewer/1
    @GetMapping("/reviewer/{reviewerId}")
    public ResponseEntity<Page<ReviewResponseDto>> getReviewsByReviewer(
            @PathVariable Long reviewerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<ReviewResponseDto> result = reviewService
                .getReviewsByReviewerId(reviewerId, page, size)
                .map(this::toDto);

        return ResponseEntity.ok(result);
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
