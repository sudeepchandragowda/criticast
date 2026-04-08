package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    Optional<Conversation> findByProducerIdAndIdeaId(Long producerId, Long ideaId);

    @Query("""
            SELECT c FROM Conversation c
            JOIN FETCH c.idea
            JOIN FETCH c.producer
            JOIN FETCH c.creator
            WHERE c.producer.id = :userId OR c.creator.id = :userId
            ORDER BY c.createdAt DESC
            """)
    List<Conversation> findAllByParticipant(@Param("userId") Long userId);
}
