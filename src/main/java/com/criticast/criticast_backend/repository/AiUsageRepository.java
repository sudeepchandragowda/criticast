package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.AiUsage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AiUsageRepository extends JpaRepository<AiUsage, Long> {
    Optional<AiUsage> findByUserIdAndFeatureAndUsageDate(Long userId, String feature, LocalDate date);
    List<AiUsage> findByUserIdAndUsageDate(Long userId, LocalDate date);
}
