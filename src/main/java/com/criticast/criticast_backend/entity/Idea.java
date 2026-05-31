package com.criticast.criticast_backend.entity;

import com.criticast.criticast_backend.entity.enums.IdeaCategory;
import com.criticast.criticast_backend.entity.enums.IdeaGenre;
import com.criticast.criticast_backend.entity.enums.IdeaStatus;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "ideas")
public class Idea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private IdeaCategory category = IdeaCategory.CONTENT;

    // ✅ Enum instead of String
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private IdeaGenre genre;

    // ✅ Helps future workflow (draft/published/locked)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private IdeaStatus status = IdeaStatus.DRAFT;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "creator_id", nullable = false)
    private User creator;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // Optional: link to an uploaded script file (path or external URL)
    @Column(length = 500)
    private String scriptUrl;

    // Optional: YouTube or Vimeo URL
    @Column(length = 500)
    private String videoUrl;

    @Column(nullable = false)
    private int totalReviews = 0;

    @Column(nullable = false)
    private double avgRating = 0.0;

    @Column(nullable = false)
    private int viewCount = 0;

    @Column(nullable = false)
    private int shortlistCount = 0;

    @Column(nullable = false)
    private double feedScore = 0.0;

    @Column(name = "last_reviewed_at")
    private LocalDateTime lastReviewedAt;

    @Column(name = "visual_pitch_json", columnDefinition = "TEXT")
    private String visualPitchJson;

    @Column(name = "visual_pitch_generated_at")
    private LocalDateTime visualPitchGeneratedAt;

    @Column(name = "word_count", nullable = false)
    private int wordCount = 0;

    @Column(name = "critiscore")
    private Double critiScore;

    @Column(name = "critiscore_label", length = 20)
    private String critiScoreLabel;

    @Column(name = "characters_json", columnDefinition = "TEXT")
    private String charactersJson;

    @Column(name = "characters_generated_at")
    private LocalDateTime charactersGeneratedAt;

    @Column(name = "pre_publish_review_json", columnDefinition = "TEXT")
    private String prePublishReviewJson;

    @Column(name = "pre_publish_review_at")
    private LocalDateTime prePublishReviewAt;

    // ✅ Automatically set timestamps
    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
