package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    Optional<Review> findByIdea_IdAndReviewer_Id(Long ideaId, Long reviewerId);
}
