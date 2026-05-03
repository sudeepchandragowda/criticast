package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.entity.enums.UserRole;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CritiScoreService {

    private static final int    M = 5;       // Bayesian confidence threshold
    private static final double C = 3.0;     // Global prior mean (1-5 scale)
    private static final double SCOUT_WEIGHT = 1.3;

    private static final double ACCLAIMED_MIN_AVG    = 4.0;
    private static final double ACCLAIMED_MAX_STDDEV = 0.8;
    private static final double DIVISIVE_MIN_STDDEV  = 1.8;
    private static final int    DIVISIVE_MIN_REVIEWS = 5;

    private final ReviewRepository reviewRepository;
    private final IdeaRepository   ideaRepository;

    public CritiScoreService(ReviewRepository reviewRepository, IdeaRepository ideaRepository) {
        this.reviewRepository = reviewRepository;
        this.ideaRepository   = ideaRepository;
    }

    @Transactional
    public void recalculate(Long ideaId) {
        List<Object[]> rows = reviewRepository.findRatingAndRoleByIdeaId(ideaId);
        if (rows.isEmpty()) {
            ideaRepository.updateCritiScore(ideaId, null, null);
            return;
        }

        double weightedSum = 0;
        double totalWeight = 0;
        double[] rawRatings = new double[rows.size()];

        for (int i = 0; i < rows.size(); i++) {
            int rating      = ((Number) rows.get(i)[0]).intValue();
            UserRole role   = (UserRole) rows.get(i)[1];
            double weight   = (role == UserRole.SCOUT || role == UserRole.ADMIN) ? SCOUT_WEIGHT : 1.0;
            weightedSum    += rating * weight;
            totalWeight    += weight;
            rawRatings[i]   = rating;
        }

        double weightedAvg = weightedSum / totalWeight;
        // Bayesian average (keeps output on 1-10 scale via ×2)
        double bayesian = ((totalWeight * weightedAvg + M * C) / (totalWeight + M)) * 2.0;
        double score    = Math.round(bayesian * 10.0) / 10.0;

        String label = computeLabel(rawRatings, weightedAvg);

        ideaRepository.updateCritiScore(ideaId, score, label);
    }

    private String computeLabel(double[] ratings, double weightedAvg) {
        if (ratings.length < 2) return null;

        double mean = 0;
        for (double r : ratings) mean += r;
        mean /= ratings.length;

        double variance = 0;
        for (double r : ratings) variance += (r - mean) * (r - mean);
        double stdDev = Math.sqrt(variance / ratings.length);

        if (ratings.length >= DIVISIVE_MIN_REVIEWS && stdDev >= DIVISIVE_MIN_STDDEV) {
            return "Divisive";
        }
        if (weightedAvg >= ACCLAIMED_MIN_AVG && stdDev <= ACCLAIMED_MAX_STDDEV) {
            return "Acclaimed";
        }
        return null;
    }
}
