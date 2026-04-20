package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.ScoutRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ScoutRequestRepository extends JpaRepository<ScoutRequest, Long> {
    List<ScoutRequest> findByStatusOrderByCreatedAtDesc(String status);
    List<ScoutRequest> findAllByOrderByCreatedAtDesc();
    Optional<ScoutRequest> findByUserIdAndStatus(Long userId, String status);
    boolean existsByUserIdAndStatus(Long userId, String status);
}
