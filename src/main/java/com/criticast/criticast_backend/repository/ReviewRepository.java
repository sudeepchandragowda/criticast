package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.Review;
import com.criticast.criticast_backend.entity.enums.IdeaGenre;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Optional<Review> findByIdea_IdAndReviewer_Id(Long ideaId, Long reviewerId);

    // Used by AiInsightService — only needs rating + comment, lazy load is fine
    List<Review> findByIdea_Id(Long ideaId);

    @EntityGraph(attributePaths = {"idea", "reviewer"})
    Page<Review> findByIdeaIdOrderByCreatedAtDesc(Long ideaId, Pageable pageable);

    @EntityGraph(attributePaths = {"idea", "reviewer"})
    Page<Review> findByReviewerIdOrderByCreatedAtDesc(Long reviewerId, Pageable pageable);

    @Modifying
    @Query("DELETE FROM Review r WHERE r.reviewer.id = :reviewerId")
    void deleteByReviewerId(@Param("reviewerId") Long reviewerId);

    long countByIdeaIdAndCreatedAtAfter(Long ideaId, java.time.LocalDateTime after);

    // For recommendation engine: find genres the user rated highly (4-5 stars)
    @Query("""
            SELECT r.idea.genre FROM Review r
            WHERE r.reviewer.id = :userId AND r.rating >= 4
            GROUP BY r.idea.genre
            ORDER BY COUNT(r) DESC
            """)
    List<IdeaGenre> findTopGenresByReviewer(@Param("userId") Long userId, Pageable pageable);

    // For CritiScore: rating + reviewer role for weighted Bayesian calculation
    @Query("SELECT r.rating, u.role FROM Review r JOIN r.reviewer u WHERE r.idea.id = :ideaId")
    List<Object[]> findRatingAndRoleByIdeaId(@Param("ideaId") Long ideaId);
}
