package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.AiCriticResponseDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.service.AiCriticService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ideas")
public class AiCriticController {

    private final AiCriticService aiCriticService;
    private final IdeaRepository ideaRepository;

    public AiCriticController(AiCriticService aiCriticService, IdeaRepository ideaRepository) {
        this.aiCriticService = aiCriticService;
        this.ideaRepository = ideaRepository;
    }

    @PostMapping("/{id}/ai-critic")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AiCriticResponseDto> critique(
            @PathVariable Long id,
            Authentication auth
    ) {
        Idea idea = ideaRepository.findWithCreatorById(id)
                .orElseThrow(() -> new NotFoundException("Idea not found"));
        // Only creator or admin can request a critique
        boolean isOwner = idea.getCreator().getEmail().equals(auth.getName());
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isOwner && !isAdmin) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(aiCriticService.critique(id));
    }
}
