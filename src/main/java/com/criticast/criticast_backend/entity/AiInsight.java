package com.criticast.criticast_backend.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "ai_insights")
public class AiInsight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idea_id", unique = true, nullable = false)
    private Idea idea;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String summary;

    // Stored as JSON: {"positive":70,"neutral":20,"negative":10}
    @Column(nullable = false, columnDefinition = "TEXT")
    private String sentimentJson;

    // Stored as JSON array: ["Great concept","Weak ending"]
    @Column(nullable = false, columnDefinition = "TEXT")
    private String keyThemesJson;

    @Column(columnDefinition = "TEXT")
    private String producerRecommendation;

    // 1–10 AI-generated score based on reviews and sentiment
    @Column
    private Integer strengthScore;

    @Column(nullable = false)
    private int reviewsCountAtGeneration;

    @Column(nullable = false)
    private LocalDateTime generatedAt;
}
