package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.CollaborateRequestDto;
import com.criticast.criticast_backend.dto.CollaboratorDto;
import com.criticast.criticast_backend.service.CollaborationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ideas/{ideaId}/collaborations")
public class CollaborationController {

    private final CollaborationService collaborationService;

    public CollaborationController(CollaborationService collaborationService) {
        this.collaborationService = collaborationService;
    }

    // Show interest in collaborating on an idea
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CollaboratorDto> addCollaboration(
            @PathVariable Long ideaId,
            @Valid @RequestBody CollaborateRequestDto request,
            Authentication auth
    ) {
        CollaboratorDto result = collaborationService.addCollaboration(ideaId, request.getRole(), auth.getName());
        return ResponseEntity.ok(result);
    }

    // Withdraw collaboration interest
    @DeleteMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> removeCollaboration(
            @PathVariable Long ideaId,
            @Valid @RequestBody CollaborateRequestDto request,
            Authentication auth
    ) {
        collaborationService.removeCollaboration(ideaId, request.getRole(), auth.getName());
        return ResponseEntity.noContent().build();
    }

    // Creator-only: see who wants to collaborate
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<CollaboratorDto>> getCollaborators(
            @PathVariable Long ideaId,
            Authentication auth
    ) {
        return ResponseEntity.ok(collaborationService.getCollaborators(ideaId, auth.getName()));
    }

    // Authenticated user: see their own interests on this idea
    @GetMapping("/mine")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<CollaboratorDto>> getMyCollaborations(
            @PathVariable Long ideaId,
            Authentication auth
    ) {
        return ResponseEntity.ok(collaborationService.getMyCollaborationsOnIdea(ideaId, auth.getName()));
    }
}
