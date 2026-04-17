package com.criticast.criticast_backend.entity;

import com.criticast.criticast_backend.entity.enums.UserRole;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
@Data
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "auth_provider", nullable = false, length = 20)
    private String authProvider = "EMAIL";

    @Column(name = "provider_id")
    private String providerId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified = false;

    @Column(name = "verification_token", unique = true)
    private String verificationToken;

    @Column(name = "verification_token_expires_at")
    private LocalDateTime verificationTokenExpiresAt;

    @Column(length = 300)
    private String bio;

    @Column(name = "website_url", length = 200)
    private String websiteUrl;

    @Column(name = "youtube_url", length = 200)
    private String youtubeUrl;

    @Column(name = "instagram_url", length = 200)
    private String instagramUrl;

    @Column(name = "facebook_url", length = 200)
    private String facebookUrl;

    @Column(name = "x_url", length = 200)
    private String xUrl;

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(name = "avatar")
    private byte[] avatar;

    @Column(name = "avatar_content_type", length = 50)
    private String avatarContentType;

    // Comma-separated, AI-validated skill tags (e.g. "Cinematography,Editing,DOP")
    @Column(columnDefinition = "TEXT")
    private String skills;
}