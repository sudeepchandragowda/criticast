package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.StorySession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StorySessionRepository extends JpaRepository<StorySession, Long> {

    List<StorySession> findByIdeaIdOrderByCreatedAtAsc(Long ideaId);

    void deleteByIdeaId(Long ideaId);
}
