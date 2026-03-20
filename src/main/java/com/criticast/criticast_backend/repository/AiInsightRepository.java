package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.AiInsight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AiInsightRepository extends JpaRepository<AiInsight, Long> {
    Optional<AiInsight> findByIdeaId(Long ideaId);
}
