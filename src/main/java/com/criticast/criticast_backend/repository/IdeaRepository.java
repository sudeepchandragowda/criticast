package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.Idea;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface IdeaRepository extends JpaRepository<Idea, Long> {
    // Custom queries (Spring auto-generates SQL)
    List<Idea> findByGenre(String genre);
    List<Idea> findByCreatorId(Long creatorId);
    List<Idea> findByCreatorIdAndGenre(Long creatorId, String genre);
}
