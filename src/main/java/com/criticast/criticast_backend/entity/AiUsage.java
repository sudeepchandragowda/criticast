package com.criticast.criticast_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "ai_usage")
public class AiUsage {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 50)
    private String feature;

    @Column(name = "usage_date", nullable = false)
    private LocalDate usageDate;

    @Column(nullable = false)
    private int count;

    public AiUsage() {}

    public AiUsage(Long userId, String feature, LocalDate usageDate) {
        this.userId    = userId;
        this.feature   = feature;
        this.usageDate = usageDate;
        this.count     = 0;
    }

    public Long getId()               { return id; }
    public Long getUserId()           { return userId; }
    public String getFeature()        { return feature; }
    public LocalDate getUsageDate()   { return usageDate; }
    public int getCount()             { return count; }
    public void setCount(int count)   { this.count = count; }
}
