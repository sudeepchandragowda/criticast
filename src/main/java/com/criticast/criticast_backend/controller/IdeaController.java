package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.CreateIdeaDto;
import com.criticast.criticast_backend.dto.IdeaResponseDto;
import com.criticast.criticast_backend.dto.ReviewSummaryDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.enums.IdeaGenre;
import com.criticast.criticast_backend.service.IdeaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ideas")
public class IdeaController {

    private final IdeaService ideaService;

    public IdeaController(IdeaService ideaService) {
        this.ideaService = ideaService;
    }

    @PostMapping
    public ResponseEntity<IdeaResponseDto> createIdea(@Valid @RequestBody CreateIdeaDto dto) {
        Idea idea = ideaService.createIdea(
                dto.getTitle(),
                dto.getDescription(),
                dto.getGenre(),      // service should parse string -> enum
                dto.getCreatorId()
        );
        return ResponseEntity.ok(toDto(idea));
    }

    @GetMapping("/genre/{genre}")
    public ResponseEntity<List<IdeaResponseDto>> getIdeasByGenre(@PathVariable IdeaGenre genre) {
        List<IdeaResponseDto> ideas = ideaService.getIdeasByGenre(genre)
                .stream()
                .map(this::toDto)
                .toList();
        return ResponseEntity.ok(ideas);
    }

    @GetMapping("/{ideaId}/reviews/summary")
    public ResponseEntity<ReviewSummaryDto> getReviewSummary(
            @PathVariable Long ideaId
    ) {
        return ResponseEntity.ok(
                ideaService.getReviewSummary(ideaId)
        );
    }

    @GetMapping("/top")
    public ResponseEntity<List<IdeaResponseDto>> getTopIdeas(
            @RequestParam(defaultValue = "10") int limit
    ) {
        List<IdeaResponseDto> ideas = ideaService.getTopIdeas(limit)
                .stream()
                .map(this::toDto)
                .toList();

        return ResponseEntity.ok(ideas);
    }

    @GetMapping("/{ideaId}")
    public ResponseEntity<IdeaResponseDto> getIdeaById(@PathVariable Long ideaId) {
        Idea idea = ideaService.getIdeaById(ideaId);
        return ResponseEntity.ok(toDto(idea));
    }



    private IdeaResponseDto toDto(Idea idea) {
        return new IdeaResponseDto(
                idea.getId(),
                idea.getTitle(),
                idea.getDescription(),
                idea.getGenre().name(),
                idea.getStatus().name(),
                idea.getCreator().getId(),
                idea.getCreator().getName(),
                idea.getCreatedAt(),
                idea.getTotalReviews(),
                idea.getAvgRating()
        );
    }
}

