package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.Review;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.ReviewRepository;
import com.criticast.criticast_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final IdeaRepository ideaRepository;
    private final UserRepository userRepository;

    public ReviewService(
            ReviewRepository reviewRepository,
            IdeaRepository ideaRepository,
            UserRepository userRepository
    ) {
        this.reviewRepository = reviewRepository;
        this.ideaRepository = ideaRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Review addOrUpdateReview(Long ideaId, Long reviewerId, int rating, String comment) {

        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new RuntimeException("Idea not found"));

        User reviewer = userRepository.findById(reviewerId)
                .orElseThrow(() -> new RuntimeException("Reviewer not found"));

        return reviewRepository.findByIdea_IdAndReviewer_Id(ideaId, reviewerId)
                .map(existing -> {
                    // UPDATE EXISTING REVIEW -> adjust avg by removing old rating, adding new rating
                    int oldTotal = idea.getTotalReviews();
                    double oldAvg = idea.getAvgRating();

                    int oldRating = existing.getRating();

                    existing.setRating(rating);
                    existing.setComment(comment);

                    if (oldTotal <= 0) oldTotal = 1; // safety

                    double sum = oldAvg * oldTotal;
                    double newAvg = (sum - oldRating + rating) / oldTotal;

                    idea.setAvgRating(newAvg);

                    return reviewRepository.save(existing);
                })
                .orElseGet(() -> {
                    // NEW REVIEW -> update metrics using incremental formula
                    Review newReview = new Review();
                    newReview.setIdea(idea);
                    newReview.setReviewer(reviewer);
                    newReview.setRating(rating);
                    newReview.setComment(comment);

                    int oldTotal = idea.getTotalReviews();
                    double oldAvg = idea.getAvgRating();

                    int newTotal = oldTotal + 1;
                    double newAvg = ((oldAvg * oldTotal) + rating) / newTotal;

                    idea.setTotalReviews(newTotal);
                    idea.setAvgRating(newAvg);

                    return reviewRepository.save(newReview);
                });
    }
    // ✅ Get all reviews for an idea
    public List<Review> getReviewsByIdeaId(Long ideaId) {
        return reviewRepository.findByIdea_Id(ideaId);
    }

    // ✅ Get all reviews by a reviewer
    public List<Review> getReviewsByReviewerId(Long reviewerId) {
        return reviewRepository.findByReviewer_Id(reviewerId);
    }
}