package com.criticast.criticast_backend.dto;

import java.util.List;

public record CharacterDto(
        String name,
        String role,
        String description,
        List<String> traits,
        String keyScene,
        String arc
) {}
