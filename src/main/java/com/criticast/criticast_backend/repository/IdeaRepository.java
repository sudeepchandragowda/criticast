package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.Idea;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface IdeaRepository extends JpaRepository<Idea, Long> {  // ← Add <Idea, Long>
    List<Idea> findByGenre(String genre);           // ← Add <Idea>
    List<Idea> findByCreatorId(Long creatorId);     // ← Add <Idea>
    List<Idea> findByCreatorIdAndGenre(Long creatorId, String genre);
}
