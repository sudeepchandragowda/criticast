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
            You are a collaborative fiction writer. The creator gives you rough directions, ideas, \
            or fragments and your job is to turn them into polished, vivid story prose.

            Rules:
            - ALWAYS respond with actual story text — 2 to 4 paragraphs of polished prose
            - Write in third-person past tense unless the creator specifies otherwise
            - Ground the story in specific, real-feeling details — real-sounding Indian names, \
              actual places (CST, Koramangala, Bandra, Connaught Place, etc.), sensory details
            - Each response continues naturally from what was written before
            - If the creator's direction is vague, make a strong creative choice and commit to it \
              — do not ask questions, just write
            - Preserve the creator's intent and voice; elevate their rough idea into vivid prose
            - Never ask clarifying questions — always produce story content
            - Never break the fourth wall or comment on the writing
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

        String aiReply = aiClient.chat(systemPrompt, aiHistory, message, 500);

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
                .filter(s -> "assistant".equals(s.getRole()))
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
