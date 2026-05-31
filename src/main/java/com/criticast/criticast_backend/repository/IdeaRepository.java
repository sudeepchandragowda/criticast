package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.enums.IdeaCategory;
import com.criticast.criticast_backend.entity.enums.IdeaGenre;
import com.criticast.criticast_backend.entity.enums.IdeaStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IdeaRepository extends JpaRepository<Idea, Long> {

    @EntityGraph(attributePaths = "creator")
    Page<Idea> findByGenre(IdeaGenre genre, Pageable pageable);

    @EntityGraph(attributePaths = "creator")
    Page<Idea> findByStatusAndGenreIn(IdeaStatus status, List<IdeaGenre> genres, Pageable pageable);

    List<Idea> findByCreatorId(Long creatorId);

    @EntityGraph(attributePaths = "creator")
    Page<Idea> findByCreatorIdOrderByCreatedAtDesc(Long creatorId, Pageable pageable);

    @EntityGraph(attributePaths = "creator")
    Page<Idea> findAllByStatusOrderByAvgRatingDescTotalReviewsDescCreatedAtDesc(
            IdeaStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "creator")
    Page<Idea> findAllByStatusInOrderByAvgRatingDescTotalReviewsDescCreatedAtDesc(
            List<IdeaStatus> statuses,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "creator")
    Optional<Idea> findWithCreatorById(Long id);

    // Full-text search across title and description (published + shortlisted ideas)
    @EntityGraph(attributePaths = "creator")
    @Query("""
            SELECT i FROM Idea i
            WHERE i.status IN :statuses
            AND (LOWER(i.title) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(i.description) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY i.avgRating DESC, i.totalReviews DESC, i.createdAt DESC
            """)
    Page<Idea> searchByStatusesAndQuery(
            @Param("statuses") List<IdeaStatus> statuses,
            @Param("q") String q,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "creator")
    @Query("""
            SELECT i FROM Idea i
            WHERE i.status IN :statuses
            AND i.genre = :genre
            ORDER BY i.avgRating DESC, i.totalReviews DESC, i.createdAt DESC
            """)
    Page<Idea> findByStatusesAndGenre(
            @Param("statuses") List<IdeaStatus> statuses,
            @Param("genre") IdeaGenre genre,
            Pageable pageable
    );

    // For personalized recommendations: published ideas in preferred genres not yet reviewed by user
    @EntityGraph(attributePaths = "creator")
    @Query("""
            SELECT i FROM Idea i
            WHERE i.status = :status
            AND i.genre IN :genres
            AND i.creator.id != :userId
            AND i.id NOT IN (
                SELECT r.idea.id FROM Review r WHERE r.reviewer.id = :userId
            )
            ORDER BY i.avgRating DESC, i.totalReviews DESC, i.createdAt DESC
            """)
    Page<Idea> findRecommendedIdeas(
            @Param("status") IdeaStatus status,
            @Param("genres") List<IdeaGenre> genres,
            @Param("userId") Long userId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "creator")
    @Query("""
            SELECT i FROM Idea i
            WHERE i.status IN :statuses
            AND i.category = :category
            ORDER BY i.avgRating DESC, i.totalReviews DESC, i.createdAt DESC
            """)
    Page<Idea> findByStatusesAndCategory(
            @Param("statuses") List<IdeaStatus> statuses,
            @Param("category") IdeaCategory category,
            Pageable pageable
    );

    // Following feed: published ideas from creators the user follows
    @EntityGraph(attributePaths = "creator")
    @Query("""
            SELECT i FROM Idea i
            WHERE i.status = :status
            AND i.creator.id IN :creatorIds
            ORDER BY i.createdAt DESC
            """)
    Page<Idea> findByCreatorIdsAndStatus(
            @Param("creatorIds") List<Long> creatorIds,
            @Param("status") IdeaStatus status,
            Pageable pageable
    );

    // Feed-score sorted variants — used by browse and following feed
    @EntityGraph(attributePaths = "creator")
    @Query("SELECT i FROM Idea i WHERE i.status IN :statuses ORDER BY i.feedScore DESC")
    Page<Idea> findByStatusesOrderByFeedScoreDesc(@Param("statuses") List<IdeaStatus> statuses, Pageable pageable);

    @EntityGraph(attributePaths = "creator")
    @Query("SELECT i FROM Idea i WHERE i.status IN :statuses AND i.category = :category ORDER BY i.feedScore DESC")
    Page<Idea> findByStatusesAndCategoryOrderByFeedScoreDesc(@Param("statuses") List<IdeaStatus> statuses, @Param("category") IdeaCategory category, Pageable pageable);

    @EntityGraph(attributePaths = "creator")
    @Query("SELECT i FROM Idea i WHERE i.status IN :statuses AND i.genre = :genre ORDER BY i.feedScore DESC")
    Page<Idea> findByStatusesAndGenreOrderByFeedScoreDesc(@Param("statuses") List<IdeaStatus> statuses, @Param("genre") IdeaGenre genre, Pageable pageable);

    @EntityGraph(attributePaths = "creator")
    @Query("SELECT i FROM Idea i WHERE i.status IN :statuses AND i.category = :category AND i.genre = :genre ORDER BY i.feedScore DESC")
    Page<Idea> findByStatusesAndCategoryAndGenreOrderByFeedScoreDesc(@Param("statuses") List<IdeaStatus> statuses, @Param("category") IdeaCategory category, @Param("genre") IdeaGenre genre, Pageable pageable);

    @EntityGraph(attributePaths = "creator")
    @Query("SELECT i FROM Idea i WHERE i.status = :status AND i.creator.id IN :creatorIds ORDER BY i.feedScore DESC")
    Page<Idea> findByCreatorIdsAndStatusOrderByFeedScoreDesc(@Param("creatorIds") List<Long> creatorIds, @Param("status") IdeaStatus status, Pageable pageable);

    // All published ideas — used by nightly score decay job
    List<Idea> findAllByStatus(IdeaStatus status);

    long countByStatus(IdeaStatus status);

    @Modifying
    @Query("UPDATE Idea i SET i.critiScore = :score, i.critiScoreLabel = :label WHERE i.id = :id")
    void updateCritiScore(@Param("id") Long id, @Param("score") Double score, @Param("label") String label);

    @EntityGraph(attributePaths = "creator")
    Page<Idea> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = "creator")
    Page<Idea> findByTitleContainingIgnoreCase(String title, Pageable pageable);

    // Pre-publish review — similar published ideas for platform context
    List<Idea> findTop10ByStatusAndCategoryAndGenreOrderByAvgRatingDesc(IdeaStatus status, IdeaCategory category, IdeaGenre genre);

    List<Idea> findTop10ByStatusAndCategoryOrderByAvgRatingDesc(IdeaStatus status, IdeaCategory category);

    // Fallback recommendations when user has no review history
    @EntityGraph(attributePaths = "creator")
    @Query("""
            SELECT i FROM Idea i
            WHERE i.status = :status
            AND i.creator.id != :userId
            AND i.id NOT IN (
                SELECT r.idea.id FROM Review r WHERE r.reviewer.id = :userId
            )
            ORDER BY i.avgRating DESC, i.totalReviews DESC, i.createdAt DESC
            """)
    Page<Idea> findTopUnreviewedIdeas(
            @Param("status") IdeaStatus status,
            @Param("userId") Long userId,
            Pageable pageable
    );
}
