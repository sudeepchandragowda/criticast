package com.criticast.criticast_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileDto {

    @NotBlank
    @Size(max = 100)
    private String name;

    @Size(max = 300)
    private String bio;

    @Size(max = 200)
    private String websiteUrl;

    @Size(max = 200)
    private String youtubeUrl;

    @Size(max = 200)
    private String instagramUrl;

    @Size(max = 200)
    private String facebookUrl;

    @Size(max = 200)
    private String xUrl;

    // Comma-separated skill tags, AI-validated before saving
    private String skills;
}
