package com.criticast.criticast_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UserResponseDto {
    private Long    id;
    private String  email;
    private String  name;
    private String  role;
    private boolean emailVerified;
    private String  bio;
    private String  websiteUrl;
    private String  youtubeUrl;
    private String  instagramUrl;
    private String  facebookUrl;
    private String  xUrl;
    private String  skills;
}
