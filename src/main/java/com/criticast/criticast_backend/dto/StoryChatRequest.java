package com.criticast.criticast_backend.dto;

import java.util.List;
import java.util.Map;

public record StoryChatRequest(
    String storyTitle,
    String genre,
    String storyContent,
    String message,
    List<Map<String, String>> history
) {}
