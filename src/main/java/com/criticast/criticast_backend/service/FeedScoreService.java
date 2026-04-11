package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.enums.IdeaStatus;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.ReviewRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Calculates and maintains the feed_score for each published idea.
 *
 * Formula:
 *   base   = bayesian_avg × log(1 + reviews + views/20) × freshness
 *   score  = base + producer_signal + velocity
 *
 * Components:
 *   bayesian_avg    = (n×avg + K×PRIOR) / (n+K)  — prevents gaming with few reviews
 *   freshness       = e^(-DECAY × days_since_last_review)  — decays from last activity, not creation
 *   producer_signal = log(1 + shortlistCount) × 2.0  — high-intent signal
 *   velocity        = recent_reviews_30d × 2.0  — rewards currently trending ideas
 */
@Service
public class FeedScoreService {

    private static final double PRIOR        = 3.5;   // assumed mean for unreviewed idea
    private static final double K            = 5.0;   // prior weight (equivalent review count)
    private static final double DECAY_RATE   = 0.01;  // λ: ~70-day half-life with no new reviews
    private static final double PRODUCER_W   = 2.0;   // shortlist signal multiplier
    private static final double VELOCITY_W   = 2.0;   // recent-review multiplier
    private static final int    VELOCITY_DAYS = 30;   // lookback window for velocity

    private final IdeaRepository   ideaRepository;
    private final ReviewRepository reviewRepository;

    public FeedScoreService(IdeaRepository ideaRepository, ReviewRepository reviewRepository) {
        this.ideaRepository   = ideaRepository;
        this.reviewRepository = reviewRepository;
    }

    /** Recalculate and persist score for a single idea. Called on review/shortlist events. */
    @Transactional
    public void recalculate(Idea idea) {
        idea.setFeedScore(computeScore(idea));
        ideaRepository.save(idea);
    }

    /**
     * Nightly job — re-scores all published ideas so time decay is applied
     * even to ideas with no recent activity.
     * Runs at 03:00 every day.
     */
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void nightlyDecay() {
        List<Idea> published = ideaRepository.findAllByStatus(IdeaStatus.PUBLISHED);
        published.forEach(idea -> idea.setFeedScore(computeScore(idea)));
        ideaRepository.saveAll(published);
    }

    // ── private ───────────────────────────────────────────────────────────────

    private double computeScore(Idea idea) {
        double n   = idea.getTotalReviews();
        double avg = n > 0 ? idea.getAvgRating() : 0.0;

        // 1. Bayesian average — anchors low-review ideas toward the global mean
        double bayesianAvg = (n * avg + K * PRIOR) / (n + K);

        // 2. Freshness — decays from last review date, not creation date
        LocalDateTime lastActivity = idea.getLastReviewedAt() != null
                ? idea.getLastReviewedAt()
                : idea.getCreatedAt();
        long daysSince = ChronoUnit.DAYS.between(lastActivity, LocalDateTime.now());
        double freshness = Math.exp(-DECAY_RATE * daysSince);

        // 3. Engagement depth — review volume + passive view signal
        double engagement = Math.log1p(n + idea.getViewCount() / 20.0);

        // 4. Base score
        double base = bayesianAvg * engagement * freshness;

        // 5. Producer signal — shortlists are high-intent, log-scaled to prevent dominance
        double producerSignal = Math.log1p(idea.getShortlistCount()) * PRODUCER_W;

        // 6. Velocity — recent reviews in last 30 days
        LocalDateTime cutoff = LocalDateTime.now().minusDays(VELOCITY_DAYS);
        long recentReviews   = reviewRepository.countByIdeaIdAndCreatedAtAfter(idea.getId(), cutoff);
        double velocity      = recentReviews * VELOCITY_W;

        return base + producerSignal + velocity;
    }
}
