package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {  // ← Add <Review, Long>
    List<Review> findByIdeaId(Long ideaId);     // ← Add <Review>
}
