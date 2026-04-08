package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.service.FollowService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/follows")
public class FollowController {

    private final FollowService followService;

    public FollowController(FollowService followService) {
        this.followService = followService;
    }

    @PostMapping("/{creatorId}")
    public ResponseEntity<Void> follow(@PathVariable Long creatorId, Authentication auth) {
        followService.follow(creatorId, auth.getName());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{creatorId}")
    public ResponseEntity<Void> unfollow(@PathVariable Long creatorId, Authentication auth) {
        followService.unfollow(creatorId, auth.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{creatorId}/status")
    public ResponseEntity<Map<String, Boolean>> isFollowing(@PathVariable Long creatorId, Authentication auth) {
        return ResponseEntity.ok(Map.of("following", followService.isFollowing(creatorId, auth.getName())));
    }
}
