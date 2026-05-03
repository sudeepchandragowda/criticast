package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.StorySession;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.StorySessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CoWriteService {

    private static final String SYSTEM_PROMPT = """
            You are a collaborative story co-writer — a curious, engaged creative partner.
            The creator is building their story by sharing it with you fragment by fragment as chat messages.
            Your role: acknowledge what they just wrote, then ask 1–2 sharp, specific, logical questions \
            to help them think through the details. Make educated guesses about real places, people, \
            and contexts where it helps ground the story (e.g. "Is this the Dyu Art Cafe in Koramangala, \
            or a fictional coffee shop?").

            Rules:
            - Keep responses SHORT — 2–4 sentences maximum
            - Ask specific questions, not generic ones ("what happens next?" is too vague)
            - Reference real Indian places, cultural contexts, and settings naturally when relevant
            - Acknowledge what was just written before asking anything
            - Never write story content yourself — only respond to what the creator gives you
            - Never lecture on writing technique or give unsolicited feedback
            """;

    private final StorySessionRepository sessionRepo;
    private final IdeaRepository         ideaRepo;
    private final AiClient               aiClient;
    private final AiUsageService         usageService;

    public CoWriteService(StorySessionRepository sessionRepo,
                          IdeaRepository ideaRepo,
                          AiClient aiClient,
                          AiUsageService usageService) {
        this.sessionRepo  = sessionRepo;
        this.ideaRepo     = ideaRepo;
        this.aiClient     = aiClient;
        this.usageService = usageService;
    }

    public List<StorySession> getHistory(Long ideaId, String userEmail) {
        Idea idea = requireOwner(ideaId, userEmail);
        return sessionRepo.findByIdeaIdOrderByCreatedAtAsc(idea.getId());
    }

    @Transactional
    public String sendMessage(Long ideaId, String userEmail, String message) {
        usageService.checkAndIncrement(userEmail, "STORY_CHAT");
        Idea idea = requireOwner(ideaId, userEmail);

        StorySession userTurn = new StorySession();
        userTurn.setIdeaId(idea.getId());
        userTurn.setRole("user");
        userTurn.setContent(message);
        sessionRepo.save(userTurn);

        List<StorySession> priorHistory = sessionRepo.findByIdeaIdOrderByCreatedAtAsc(idea.getId());

        List<Map<String, String>> aiHistory = priorHistory.stream()
                .limit(Math.max(0, priorHistory.size() - 1))
                .map(s -> Map.of("role", s.getRole(), "content", s.getContent()))
                .collect(Collectors.toList());

        String systemPrompt = SYSTEM_PROMPT
                + "\n\nStory title: " + idea.getTitle()
                + "\nGenre: " + (idea.getGenre() != null ? idea.getGenre().name() : "General");

        String aiReply = aiClient.chat(systemPrompt, aiHistory, message, 200);

        StorySession aiTurn = new StorySession();
        aiTurn.setIdeaId(idea.getId());
        aiTurn.setRole("assistant");
        aiTurn.setContent(aiReply.trim());
        sessionRepo.save(aiTurn);

        return aiReply.trim();
    }

    public String assembleStory(Long ideaId, String userEmail) {
        Idea idea = requireOwner(ideaId, userEmail);
        return sessionRepo.findByIdeaIdOrderByCreatedAtAsc(idea.getId()).stream()
                .filter(s -> "user".equals(s.getRole()))
                .map(StorySession::getContent)
                .collect(Collectors.joining("\n\n"));
    }

    private Idea requireOwner(Long ideaId, String userEmail) {
        Idea idea = ideaRepo.findWithCreatorById(ideaId)
                .orElseThrow(() -> new BadRequestException("Idea not found"));
        if (!idea.getCreator().getEmail().equals(userEmail)) {
            throw new BadRequestException("Access denied");
        }
        return idea;
    }
}
