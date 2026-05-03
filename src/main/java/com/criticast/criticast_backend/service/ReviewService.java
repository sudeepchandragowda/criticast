package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.Review;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.entity.enums.IdeaStatus;
import com.criticast.criticast_backend.entity.enums.NotificationType;
import com.criticast.criticast_backend.dto.ReviewSummaryDto;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.ReviewRepository;
import com.criticast.criticast_backend.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final IdeaRepository ideaRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final FeedScoreService feedScoreService;
    private final CritiScoreService critiScoreService;

    public ReviewService(ReviewRepository reviewRepository,
                         IdeaRepository ideaRepository,
                         UserRepository userRepository,
                         NotificationService notificationService,
                         FeedScoreService feedScoreService,
                         CritiScoreService critiScoreService) {
        this.reviewRepository = reviewRepository;
        this.ideaRepository = ideaRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.feedScoreService = feedScoreService;
        this.critiScoreService = critiScoreService;
    }

    @Transactional
    public void deleteReview(Long reviewId, String reviewerEmail) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Review not found"));

        User reviewer = userRepository.findByEmail(reviewerEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (!review.getReviewer().getId().equals(reviewer.getId())) {
            throw new BadRequestException("You can only delete your own reviews");
        }

        Idea idea = review.getIdea();
        int newTotal = Math.max(idea.getTotalReviews() - 1, 0);
        double newAvg = newTotal == 0 ? 0.0
                : (idea.getAvgRating() * idea.getTotalReviews() - review.getRating()) / newTotal;

        idea.setTotalReviews(newTotal);
        idea.setAvgRating(newAvg);
        ideaRepository.save(idea);

        reviewRepository.delete(review);
        feedScoreService.recalculate(idea);
        critiScoreService.recalculate(idea.getId());
    }

    @Transactional
    public Review addOrUpdateReview(Long ideaId, String reviewerEmail, int rating, String comment) {
        Idea idea = ideaRepository.findWithCreatorById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));

        if (idea.getStatus() != IdeaStatus.PUBLISHED) {
            throw new BadRequestException("Reviews are only allowed on PUBLISHED ideas");
        }

        User reviewer = userRepository.findByEmail(reviewerEmail)
                .orElseThrow(() -> new NotFoundException("User not found"));

        // Creators cannot review their own ideas
        if (idea.getCreator().getId().equals(reviewer.getId())) {
            throw new BadRequestException("You cannot review your own idea");
        }

        return reviewRepository.findByIdea_IdAndReviewer_Id(ideaId, reviewer.getId())
                .map(existing -> updateExisting(existing, idea, rating, comment))
                .orElseGet(() -> createNew(idea, reviewer, rating, comment));
    }

    @Transactional(readOnly = true)
    public ReviewSummaryDto getReviewSummary(Long ideaId) {
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));
        return new ReviewSummaryDto(idea.getId(), idea.getTotalReviews(), idea.getAvgRating());
    }

    @Transactional(readOnly = true)
    public Page<Review> getReviewsByIdeaId(Long ideaId, int page, int size) {
        return reviewRepository.findByIdeaIdOrderByCreatedAtDesc(ideaId, pageable(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Review> getReviewsByReviewerId(Long reviewerId, int page, int size) {
        return reviewRepository.findByReviewerIdOrderByCreatedAtDesc(reviewerId, pageable(page, size));
    }

    // --- helpers ---

    private Review updateExisting(Review existing, Idea idea, int newRating, String newComment) {
        int total = Math.max(idea.getTotalReviews(), 1);
        double newAvg = (idea.getAvgRating() * total - existing.getRating() + newRating) / total;

        existing.setRating(newRating);
        existing.setComment(newComment);
        idea.setAvgRating(Math.round(newAvg * 100.0) / 100.0);
        idea.setLastReviewedAt(LocalDateTime.now());
        ideaRepository.save(idea);

        Review saved = reviewRepository.save(existing);
        feedScoreService.recalculate(idea);
        critiScoreService.recalculate(idea.getId());
        return saved;
    }

    private Review createNew(Idea idea, User reviewer, int rating, String comment) {
        Review review = new Review();
        review.setIdea(idea);
        review.setReviewer(reviewer);
        review.setRating(rating);
        review.setComment(comment);

        int newTotal = idea.getTotalReviews() + 1;
        double newAvg = (idea.getAvgRating() * idea.getTotalReviews() + rating) / newTotal;
        idea.setTotalReviews(newTotal);
        idea.setAvgRating(Math.round(newAvg * 100.0) / 100.0);
        idea.setLastReviewedAt(LocalDateTime.now());

        Review saved = reviewRepository.save(review);

        notificationService.create(
                idea.getCreator(),
                NotificationType.REVIEWED,
                reviewer.getName() + " left a " + rating + "-star review on \"" + idea.getTitle() + "\".",
                idea.getId(),
                null
        );

        feedScoreService.recalculate(idea);
        critiScoreService.recalculate(idea.getId());
        return saved;
    }

    private Pageable pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), size <= 0 ? 10 : Math.min(size, 100));
    }
}
