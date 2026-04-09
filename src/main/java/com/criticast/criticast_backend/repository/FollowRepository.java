package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.Follow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FollowRepository extends JpaRepository<Follow, Long> {

    boolean existsByFollowerIdAndCreatorId(Long followerId, Long creatorId);

    Optional<Follow> findByFollowerIdAndCreatorId(Long followerId, Long creatorId);

    long countByCreatorId(Long creatorId);

    long countByFollowerId(Long followerId);

    @Query("SELECT f FROM Follow f JOIN FETCH f.follower WHERE f.creator.id = :creatorId")
    List<Follow> findByCreatorId(@Param("creatorId") Long creatorId);

    @Query("SELECT f FROM Follow f JOIN FETCH f.creator WHERE f.follower.id = :followerId")
    List<Follow> findByFollowerId(@Param("followerId") Long followerId);
}
