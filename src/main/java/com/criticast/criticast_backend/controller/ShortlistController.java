package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.IdeaResponseDto;
import com.criticast.criticast_backend.dto.ShortlisterDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.service.ShortlistService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/shortlists")
public class ShortlistController {

    private final ShortlistService shortlistService;

    public ShortlistController(ShortlistService shortlistService) {
        this.shortlistService = shortlistService;
    }

    // Add an idea to the producer's private shortlist
    @PostMapping("/{ideaId}")
    @PreAuthorize("hasAnyRole('SCOUT', 'ADMIN')")
    public ResponseEntity<Void> addShortlist(
            @PathVariable Long ideaId,
            Authentication auth
    ) {
        shortlistService.addShortlist(ideaId, auth.getName());
        return ResponseEntity.noContent().build();
    }

    // Remove an idea from the producer's shortlist
    @DeleteMapping("/{ideaId}")
    @PreAuthorize("hasAnyRole('SCOUT', 'ADMIN')")
    public ResponseEntity<Void> removeShortlist(
            @PathVariable Long ideaId,
            Authentication auth
    ) {
        shortlistService.removeShortlist(ideaId, auth.getName());
        return ResponseEntity.noContent().build();
    }

    // Check if a specific idea is shortlisted by this producer
    @GetMapping("/{ideaId}/status")
    @PreAuthorize("hasAnyRole('SCOUT', 'ADMIN')")
    public ResponseEntity<Map<String, Boolean>> checkShortlist(
            @PathVariable Long ideaId,
            Authentication auth
    ) {
        boolean shortlisted = shortlistService.isShortlisted(ideaId, auth.getName());
        return ResponseEntity.ok(Map.of("shortlisted", shortlisted));
    }

    // Get all producers who shortlisted a specific idea (creator or admin only)
    @GetMapping("/idea/{ideaId}/producers")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<ShortlisterDto>> getShortlisters(
            @PathVariable Long ideaId,
            Authentication auth
    ) {
        return ResponseEntity.ok(shortlistService.getShortlistersByIdeaId(ideaId, auth.getName()));
    }

    // Get all ideas shortlisted by this producer
    @GetMapping
    @PreAuthorize("hasAnyRole('SCOUT', 'ADMIN')")
    public ResponseEntity<List<IdeaResponseDto>> getMyShortlists(Authentication auth) {
        List<Idea> ideas = shortlistService.getShortlistedIdeas(auth.getName());
        return ResponseEntity.ok(ideas.stream().map(this::toDto).toList());
    }

    private IdeaResponseDto toDto(Idea idea) {
        return new IdeaResponseDto(
                idea.getId(),
                idea.getTitle(),
                idea.getDescription(),
                idea.getCategory().name(),
                idea.getGenre().name(),
                idea.getStatus().name(),
                idea.getCreator().getId(),
                idea.getCreator().getName(),
                idea.getCreatedAt(),
                idea.getUpdatedAt(),
                idea.getTotalReviews(),
                idea.getAvgRating(),
                idea.getScriptUrl(),
                idea.getVideoUrl(), false,
                idea.getViewCount(), 0, 0, idea.getWordCount(),
                idea.getCritiScore(), idea.getCritiScoreLabel()
        );
    }
}
