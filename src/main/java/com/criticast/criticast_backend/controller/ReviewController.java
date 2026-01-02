package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.entity.Review;
import com.criticast.criticast_backend.service.ReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    @Autowired
    private ReviewService reviewService;

    @PostMapping
    public ResponseEntity<Review> createReview(
            @RequestParam Long ideaId,
            @RequestParam int rating,
            @RequestParam String comment) {
        Review review = reviewService.createReview(ideaId, rating, comment);
        return ResponseEntity.ok(review);
    }

    @GetMapping("/idea/{ideaId}")
    public ResponseEntity<List<Review>> getReviewsByIdea(@PathVariable Long ideaId) {
        List<Review> reviews = reviewService.getReviewsByIdea(ideaId);
        return ResponseEntity.ok(reviews);
    }
}
