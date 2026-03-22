package com.criticast.criticast_backend.dto;

public class RecommendationDto {

    private IdeaResponseDto idea;
    private String reason;

    public RecommendationDto(IdeaResponseDto idea, String reason) {
        this.idea = idea;
        this.reason = reason;
    }

    public IdeaResponseDto getIdea()  { return idea; }
    public String getReason()         { return reason; }
}
