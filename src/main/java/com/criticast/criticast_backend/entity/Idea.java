package com.criticast.criticast_backend.entity;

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

    @Column(nullable = false, length = 200)  // ← Business limit
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")  // ← Long text
    private String description;

    @Column(nullable = false)
    private String genre;  // ← Filter/Search key

    // *** RELATIONSHIP DESIGN ***
    @ManyToOne(optional = false, fetch = FetchType.LAZY)  // ← 1 Creator → Many Ideas
    @JoinColumn(name = "creator_id")                     // ← Foreign Key column
    private User creator;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // *** DERIVED FIELDS *** (Business Metrics)
    @Column(nullable = false)
    private int totalReviews = 0;

    @Column(nullable = false)  // ← Remove precision/scale
    private double avgRating = 0.0;
}
