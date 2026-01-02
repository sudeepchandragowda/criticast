package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.CreateIdeaDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.service.IdeaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/ideas")
public class IdeaController {

    @Autowired
    private IdeaService ideaService;

    @PostMapping
    public ResponseEntity<Idea> createIdea(@Valid @RequestBody CreateIdeaDto dto) {
        Idea idea = ideaService.createIdea(
                dto.getTitle(),
                dto.getDescription(),
                dto.getGenre(),
                dto.getCreatorId()
        );
        return ResponseEntity.ok(idea);
    }

    @GetMapping("/genre/{genre}")
    public ResponseEntity<List<Idea>> getIdeasByGenre(@PathVariable String genre) {
        List<Idea> ideas = ideaService.getIdeasByGenre(genre);
        return ResponseEntity.ok(ideas);
    }
}
