package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.entity.enums.IdeaStatus;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.ReviewRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final IdeaRepository ideaRepository;
    private final ReviewRepository reviewRepository;

    public StatsController(IdeaRepository ideaRepository, ReviewRepository reviewRepository) {
        this.ideaRepository = ideaRepository;
        this.reviewRepository = reviewRepository;
    }

    @GetMapping
    public Map<String, Long> getStats() {
        long publishedIdeas = ideaRepository.countByStatus(IdeaStatus.PUBLISHED);
        long totalReviews   = reviewRepository.count();
        return Map.of(
                "publishedIdeas", publishedIdeas,
                "totalReviews",   totalReviews
        );
    }
}
