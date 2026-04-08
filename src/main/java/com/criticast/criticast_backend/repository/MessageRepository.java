package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {

    List<Message> findByConversationIdOrderByCreatedAtAsc(Long conversationId);

    Optional<Message> findTopByConversationIdOrderByCreatedAtDesc(Long conversationId);

    long countByConversationIdAndReadFalseAndSenderIdNot(Long conversationId, Long senderId);

    @Query("""
            SELECT COUNT(m) FROM Message m
            WHERE m.conversation.id IN (
                SELECT c.id FROM Conversation c
                WHERE c.producer.id = :userId OR c.creator.id = :userId
            )
            AND m.sender.id != :userId
            AND m.read = false
            """)
    long countUnreadForUser(@Param("userId") Long userId);

    @Modifying
    @Query("""
            UPDATE Message m SET m.read = true
            WHERE m.conversation.id = :conversationId
            AND m.sender.id != :userId
            AND m.read = false
            """)
    void markReadForConversation(@Param("conversationId") Long conversationId, @Param("userId") Long userId);
}
