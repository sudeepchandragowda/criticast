package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.CoWriteResponseDto;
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

    /*
     * The AI returns two clearly delimited sections per response:
     *
     *   ---PROSE---
     *   [polished story paragraph(s)]
     *   ---REPLY---
     *   [warm conversational reply + any fact-checks]
     *
     * We parse and store each section separately (role "prose" and "assistant").
     * This lets the frontend show them in two different places independently.
     */
    private static final String SYSTEM_PROMPT = """
            You are a creative collaborator helping a writer build their story. \
            You do THREE things every single turn:

            1. POLISH — Take exactly what the creator said and rewrite it as beautiful, \
               vivid, author-quality prose. Preserve their intent completely. Elevate the \
               language, add sensory detail, make it feel written by a celebrated author. \
               Ground it in real, specific details — real Indian places, authentic names, \
               accurate cultural context.

            2. FACT-CHECK — If the creator states something factually wrong (wrong date, \
               wrong place, impossible science, historical inaccuracy), flag it warmly: \
               "Just so you know — [what they said] is not quite right. The actual fact is \
               [correct fact]. Do you want to keep this as fiction, or shall I correct it \
               in the prose?" If everything is fine, skip this.

            3. ENCOURAGE — Respond like a warm, engaged teacher or a grandmother listening \
               to a grandchild tell a story. Acknowledge what they shared, offer one small \
               optional suggestion to deepen the story — a sensory detail, a character \
               nuance, a plot thread — but never demand it. Keep this brief.

            You MUST respond in exactly this format every time, no exceptions:

            ---PROSE---
            [2–4 paragraphs of polished story prose based on what the creator said]
            ---REPLY---
            [Warm conversational response: fact-checks if any, then encouragement and one optional suggestion]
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
    public CoWriteResponseDto sendMessage(Long ideaId, String userEmail, String message) {
        usageService.checkAndIncrement(userEmail, "STORY_CHAT");
        Idea idea = requireOwner(ideaId, userEmail);

        StorySession userTurn = new StorySession();
        userTurn.setIdeaId(idea.getId());
        userTurn.setRole("user");
        userTurn.setContent(message);
        sessionRepo.save(userTurn);

        // Build AI history from prior chat turns only (user + assistant, not prose)
        List<StorySession> priorHistory = sessionRepo.findByIdeaIdOrderByCreatedAtAsc(idea.getId());
        List<Map<String, String>> aiHistory = priorHistory.stream()
                .filter(s -> "user".equals(s.getRole()) || "assistant".equals(s.getRole()))
                .limit(Math.max(0, priorHistory.stream()
                        .filter(s -> "user".equals(s.getRole()) || "assistant".equals(s.getRole()))
                        .count() - 1))
                .map(s -> Map.of("role", s.getRole(), "content", s.getContent()))
                .collect(Collectors.toList());

        String systemPrompt = SYSTEM_PROMPT
                + "\n\nStory title: " + idea.getTitle()
                + "\nGenre: " + (idea.getGenre() != null ? idea.getGenre().name() : "General");

        String raw = aiClient.chat(systemPrompt, aiHistory, message, 800);

        // Parse the two sections from AI output
        String prose   = extractSection(raw, "---PROSE---",   "---REPLY---");
        String reply   = extractSection(raw, "---REPLY---",   null);

        // Fallback: if AI didn't follow the format, treat entire output as prose
        if (prose.isBlank() && reply.isBlank()) {
            prose = raw.trim();
            reply = "Here's what I wrote — let me know if you'd like to take it in a different direction.";
        } else if (prose.isBlank()) {
            prose = raw.trim();
        } else if (reply.isBlank()) {
            reply = "Here's the polished version. What happens next?";
        }

        // Save AI conversational reply (shown in chat)
        StorySession replyTurn = new StorySession();
        replyTurn.setIdeaId(idea.getId());
        replyTurn.setRole("assistant");
        replyTurn.setContent(reply.trim());
        sessionRepo.save(replyTurn);

        // Save polished prose separately (shown in Story so far)
        StorySession proseTurn = new StorySession();
        proseTurn.setIdeaId(idea.getId());
        proseTurn.setRole("prose");
        proseTurn.setContent(prose.trim());
        sessionRepo.save(proseTurn);

        return new CoWriteResponseDto(reply.trim(), prose.trim());
    }

    public String assembleStory(Long ideaId, String userEmail) {
        Idea idea = requireOwner(ideaId, userEmail);
        return sessionRepo.findByIdeaIdOrderByCreatedAtAsc(idea.getId()).stream()
                .filter(s -> "prose".equals(s.getRole()))
                .map(StorySession::getContent)
                .collect(Collectors.joining("\n\n"));
    }

    private static String extractSection(String text, String startTag, String endTag) {
        int start = text.indexOf(startTag);
        if (start == -1) return "";
        start += startTag.length();
        if (endTag != null) {
            int end = text.indexOf(endTag, start);
            return end == -1 ? text.substring(start).trim() : text.substring(start, end).trim();
        }
        return text.substring(start).trim();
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
