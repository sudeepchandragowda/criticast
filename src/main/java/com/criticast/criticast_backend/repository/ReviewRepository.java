package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    Optional<Review> findByIdea_IdAndReviewer_Id(Long ideaId, Long reviewerId);

    List<Review> findByIdea_Id(Long ideaId);

    List<Review> findByReviewer_Id(Long reviewerId);

    Page<Review> findByIdeaIdOrderByCreatedAtDesc(Long ideaId, Pageable pageable);

    Page<Review> findByReviewerIdOrderByCreatedAtDesc(Long reviewerId, Pageable pageable);
}
