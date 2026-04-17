package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.CollaboratorDto;
import com.criticast.criticast_backend.entity.Collaboration;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.CollaborationRepository;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class CollaborationService {

    private final CollaborationRepository collaborationRepository;
    private final IdeaRepository ideaRepository;
    private final UserService userService;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${anthropic.api.key:}")
    private String apiKey;

    @Value("${anthropic.model:claude-sonnet-4-6}")
    private String model;

    public CollaborationService(CollaborationRepository collaborationRepository,
                                IdeaRepository ideaRepository,
                                UserService userService) {
        this.collaborationRepository = collaborationRepository;
        this.ideaRepository = ideaRepository;
        this.userService = userService;
        this.restClient = RestClient.create();
        this.objectMapper = new ObjectMapper();
    }

    // --- Skill validation ---

    public String validateAndNormalizeSkills(String rawSkills) {
        if (rawSkills == null || rawSkills.isBlank()) return null;
        if (apiKey == null || apiKey.isBlank()) {
            throw new BadRequestException("AI service is not configured. Set ANTHROPIC_API_KEY.");
        }

        String prompt = """
                You are validating skills that a user wants to add to their professional profile on a creative collaboration platform.

                The platform supports four domains: Content (film/TV/web series), Business, Product, and Creative.

                The user submitted these skills: "%s"

                For EACH skill:
                1. Determine if it is a real, universally recognized professional skill or discipline.
                2. Remove any skills that are vague, made-up, or not a legitimate industry-recognized skill.
                3. Normalize the spelling/capitalization to the standard industry form (e.g. "cinematograpy" → "Cinematography", "dop" → "DOP", "ux" → "UX Design").

                Respond with ONLY a valid JSON object — no markdown, no extra text:
                {
                  "validSkills": ["<skill1>", "<skill2>"],
                  "rejected": ["<rejected skill and reason>"]
                }
                If all skills are invalid, validSkills should be an empty array.
                """.formatted(rawSkills);

        String response = callClaude(prompt);
        try {
            JsonNode node = objectMapper.readTree(response);
            JsonNode valid = node.get("validSkills");
            if (valid == null || valid.isEmpty()) {
                throw new BadRequestException("None of the provided skills are recognized industry skills. Please use standard professional skill names.");
            }
            StringBuilder result = new StringBuilder();
            for (JsonNode skill : valid) {
                if (!result.isEmpty()) result.append(",");
                result.append(skill.asText().trim());
            }
            return result.toString();
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new BadRequestException("Could not validate skills. Please try again.");
        }
    }

    public String validateRole(String role, String ideaCategory, String userSkills) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new BadRequestException("AI service is not configured. Set ANTHROPIC_API_KEY.");
        }

        String prompt = """
                You are a gatekeeper for a creative collaboration platform. A user wants to show interest in collaborating on an idea.

                Idea category: %s
                Role they want to collaborate as: "%s"
                User's skills on their profile: "%s"

                Check all three:
                1. Is "%s" a real, universally recognized professional role? (Not vague or made-up)
                2. Does this role belong to the "%s" domain?
                3. Do the user's skills reasonably qualify them for this role? At least one skill should be relevant.

                Respond with ONLY a valid JSON object — no markdown, no extra text:
                {
                  "allowed": true or false,
                  "normalizedRole": "<standard industry name for the role, properly capitalized>",
                  "reason": "<one sentence explanation if not allowed, empty string if allowed>"
                }
                """.formatted(ideaCategory, role, userSkills != null ? userSkills : "none", role, ideaCategory);

        String response = callClaude(prompt);
        try {
            JsonNode node = objectMapper.readTree(response);
            boolean allowed = node.get("allowed").asBoolean();
            if (!allowed) {
                String reason = node.get("reason").asText();
                throw new BadRequestException(reason.isBlank() ? "This role is not valid for this idea's category or your skills don't match." : reason);
            }
            return node.get("normalizedRole").asText().trim();
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new BadRequestException("Could not validate role. Please try again.");
        }
    }

    // --- Collaboration actions ---

    @Transactional
    public CollaboratorDto addCollaboration(Long ideaId, String role, String userEmail) {
        User user = userService.getByEmail(userEmail);
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));

        if (!"PUBLISHED".equals(idea.getStatus().name())) {
            throw new BadRequestException("You can only show interest in published ideas.");
        }
        if (idea.getCreator().getId().equals(user.getId())) {
            throw new BadRequestException("You cannot show interest in your own idea.");
        }
        if (user.getSkills() == null || user.getSkills().isBlank()) {
            throw new BadRequestException("Please add skills to your profile before showing collaboration interest.");
        }

        // AI validates role
        String normalizedRole = validateRole(role, idea.getCategory().name(), user.getSkills());

        if (collaborationRepository.existsByUserIdAndIdeaIdAndRole(user.getId(), ideaId, normalizedRole)) {
            throw new BadRequestException("You have already shown interest as " + normalizedRole + " on this idea.");
        }

        Collaboration collaboration = new Collaboration();
        collaboration.setUser(user);
        collaboration.setIdea(idea);
        collaboration.setRole(normalizedRole);
        collaborationRepository.save(collaboration);

        return toDto(collaboration);
    }

    @Transactional
    public void removeCollaboration(Long ideaId, String role, String userEmail) {
        User user = userService.getByEmail(userEmail);
        Collaboration collaboration = collaborationRepository
                .findByUserIdAndIdeaIdAndRole(user.getId(), ideaId, role)
                .orElseThrow(() -> new NotFoundException("Collaboration interest not found."));
        collaborationRepository.delete(collaboration);
    }

    @Transactional(readOnly = true)
    public List<CollaboratorDto> getCollaborators(Long ideaId, String requestingUserEmail) {
        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));
        User requester = userService.getByEmail(requestingUserEmail);
        if (!idea.getCreator().getId().equals(requester.getId())) {
            throw new BadRequestException("Only the creator can view collaborators.");
        }
        return collaborationRepository.findByIdeaIdWithUser(ideaId)
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<CollaboratorDto> getMyCollaborationsOnIdea(Long ideaId, String userEmail) {
        User user = userService.getByEmail(userEmail);
        return collaborationRepository.findByUserIdAndIdeaId(user.getId(), ideaId)
                .stream().map(this::toDto).toList();
    }

    // --- Helpers ---

    private CollaboratorDto toDto(Collaboration c) {
        User u = c.getUser();
        return new CollaboratorDto(
                u.getId(),
                u.getName(),
                c.getRole(),
                u.getSkills(),
                u.getAvatar() != null,
                c.getCreatedAt()
        );
    }

    private String callClaude(String prompt) {
        Map<String, Object> body = Map.of(
                "model", model,
                "max_tokens", 512,
                "messages", List.of(Map.of("role", "user", "content", prompt))
        );
        try {
            Map<?, ?> response = restClient.post()
                    .uri("https://api.anthropic.com/v1/messages")
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", "2023-06-01")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> content = (List<Map<String, Object>>) response.get("content");
            return (String) content.get(0).get("text");
        } catch (Exception e) {
            throw new BadRequestException("AI validation service unavailable. Please try again.");
        }
    }
}
