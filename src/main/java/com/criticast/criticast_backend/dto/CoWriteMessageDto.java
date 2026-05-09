package com.criticast.criticast_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CoWriteMessageDto(
    @NotBlank
    @Size(max = 2000)
    String message,
    @Size(max = 20000)
    String storyContent   // current story panel text — optional, sent for story-level operations
) {}
