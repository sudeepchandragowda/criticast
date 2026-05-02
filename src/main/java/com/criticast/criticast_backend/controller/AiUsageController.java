package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.service.AiUsageService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/ai/usage")
public class AiUsageController {

    private final AiUsageService usageService;

    public AiUsageController(AiUsageService usageService) {
        this.usageService = usageService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Map<String, Integer>>> getUsage(Authentication auth) {
        return ResponseEntity.ok(usageService.getUsage(auth.getName()));
    }
}
