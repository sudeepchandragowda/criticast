package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.Collaboration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CollaborationRepository extends JpaRepository<Collaboration, Long> {

    boolean existsByUserIdAndIdeaIdAndRole(Long userId, Long ideaId, String role);

    Optional<Collaboration> findByUserIdAndIdeaIdAndRole(Long userId, Long ideaId, String role);

    int countByIdeaId(Long ideaId);

    @Query("SELECT c FROM Collaboration c JOIN FETCH c.user WHERE c.idea.id = :ideaId ORDER BY c.createdAt DESC")
    List<Collaboration> findByIdeaIdWithUser(@Param("ideaId") Long ideaId);

    @Query("SELECT c FROM Collaboration c WHERE c.user.id = :userId AND c.idea.id = :ideaId")
    List<Collaboration> findByUserIdAndIdeaId(@Param("userId") Long userId, @Param("ideaId") Long ideaId);
}
