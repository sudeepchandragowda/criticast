package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.Shortlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ShortlistRepository extends JpaRepository<Shortlist, Long> {

    boolean existsByProducerIdAndIdeaId(Long producerId, Long ideaId);

    int countByIdeaId(Long ideaId);

    Optional<Shortlist> findByProducerIdAndIdeaId(Long producerId, Long ideaId);

    @Query("SELECT s FROM Shortlist s JOIN FETCH s.idea i JOIN FETCH i.creator WHERE s.producer.id = :producerId ORDER BY s.createdAt DESC")
    List<Shortlist> findByProducerIdWithIdea(@Param("producerId") Long producerId);

    @Query("SELECT s FROM Shortlist s JOIN FETCH s.producer WHERE s.idea.id = :ideaId ORDER BY s.createdAt DESC")
    List<Shortlist> findByIdeaIdWithProducer(@Param("ideaId") Long ideaId);
}
