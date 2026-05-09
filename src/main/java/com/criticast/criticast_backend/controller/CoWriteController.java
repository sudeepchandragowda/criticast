package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.CoWriteMessageDto;
import com.criticast.criticast_backend.dto.CoWriteResponseDto;
import com.criticast.criticast_backend.dto.StorySessionDto;
import com.criticast.criticast_backend.service.CoWriteService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ideas/{ideaId}/co-write")
public class CoWriteController {

    private final CoWriteService coWriteService;

    public CoWriteController(CoWriteService coWriteService) {
        this.coWriteService = coWriteService;
    }

    @GetMapping
    public ResponseEntity<List<StorySessionDto>> getHistory(
            @PathVariable Long ideaId,
            Authentication auth) {
        List<StorySessionDto> history = coWriteService.getHistory(ideaId, auth.getName())
                .stream()
                .map(s -> new StorySessionDto(s.getId(), s.getRole(), s.getContent(), s.getCreatedAt()))
                .toList();
        return ResponseEntity.ok(history);
    }

    @PostMapping
    public ResponseEntity<CoWriteResponseDto> sendMessage(
            @PathVariable Long ideaId,
            @Valid @RequestBody CoWriteMessageDto dto,
            Authentication auth) {
        return ResponseEntity.ok(coWriteService.sendMessage(ideaId, auth.getName(), dto.message(), dto.storyContent()));
    }

    @GetMapping("/assemble")
    public ResponseEntity<Map<String, String>> assembleStory(
            @PathVariable Long ideaId,
            Authentication auth) {
        String story = coWriteService.assembleStory(ideaId, auth.getName());
        return ResponseEntity.ok(Map.of("story", story));
    }
}
