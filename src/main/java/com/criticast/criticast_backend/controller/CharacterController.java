package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.CharacterDto;
import com.criticast.criticast_backend.service.AiUsageService;
import com.criticast.criticast_backend.service.CharacterExtractionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ideas/{ideaId}/characters")
public class CharacterController {

    private final CharacterExtractionService characterService;
    private final AiUsageService usageService;

    public CharacterController(CharacterExtractionService characterService, AiUsageService usageService) {
        this.characterService = characterService;
        this.usageService = usageService;
    }

    /** Generate (or regenerate) characters from the story. Owner/Admin only. */
    @PostMapping
    public ResponseEntity<List<CharacterDto>> generate(
            @PathVariable Long ideaId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        usageService.checkAndIncrement(userDetails.getUsername(), "CHARACTER_EXTRACT");
        return ResponseEntity.ok(characterService.generate(ideaId));
    }

    /** Fetch cached characters. Public (covered by GET /api/ideas/** in SecurityConfig). */
    @GetMapping
    public ResponseEntity<List<CharacterDto>> get(@PathVariable Long ideaId) {
        return ResponseEntity.ok(characterService.get(ideaId));
    }
}
