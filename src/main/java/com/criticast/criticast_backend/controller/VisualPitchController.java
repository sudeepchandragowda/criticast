package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.VisualPitchResponseDto;
import com.criticast.criticast_backend.service.VisualPitchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ideas/{ideaId}/visual-pitch")
public class VisualPitchController {

    private final VisualPitchService visualPitchService;

    public VisualPitchController(VisualPitchService visualPitchService) {
        this.visualPitchService = visualPitchService;
    }

    /** Generate (or regenerate) the visual pitch. Requires authentication. */
    @PostMapping
    public ResponseEntity<VisualPitchResponseDto> generate(@PathVariable Long ideaId) {
        return ResponseEntity.ok(visualPitchService.generate(ideaId));
    }

    /** Fetch cached visual pitch. Public (covered by GET /api/ideas/** in SecurityConfig). */
    @GetMapping
    public ResponseEntity<VisualPitchResponseDto> get(@PathVariable Long ideaId) {
        return ResponseEntity.ok(visualPitchService.get(ideaId));
    }
}
