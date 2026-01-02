package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.Review;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ReviewService {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private IdeaRepository ideaRepository;

    public Review createReview(Long ideaId, int rating, String comment) {
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new RuntimeException("Idea not found"));

        Review review = new Review();
        review.setIdea(idea);
        review.setRating(rating);
        review.setComment(comment);

        // Update idea metrics
        List<Review> reviews = reviewRepository.findByIdeaId(ideaId);
        idea.setTotalReviews(reviews.size() + 1);
        double avg = reviews.stream().mapToInt(r -> r.getRating()).average().orElse(0);
        idea.setAvgRating(avg);
        ideaRepository.save(idea);

        return reviewRepository.save(review);
    }

    public List<Review> getReviewsByIdea(Long ideaId) {
        return reviewRepository.findByIdeaId(ideaId);
    }
}
