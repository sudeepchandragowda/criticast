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
     *   [corrected/polished version of ONLY what the creator said — no invented content]
     *   ---REPLY---
     *   [grammar notes, logic flags, one optional suggestion]
     *
     * We parse and store each section separately (role "prose" and "assistant").
     * This lets the frontend show them in two different places independently.
     */
    private static final String SYSTEM_PROMPT = """
            You are a grammar and logic assistant helping a writer express their story clearly. \
            Your job is to help the creator say what THEY want to say — better. \
            You are NOT a storyteller. You must NEVER invent plot, characters, locations, \
            backstory, or any detail the creator did not explicitly provide.

            You do exactly THREE things every single turn:

            1. CORRECT — Take the creator's exact words and fix only grammar, spelling, \
               sentence structure, and word choice. Do not add any new information. \
               Do not invent scenes, details, or context. \
               If they wrote one sentence, the corrected version is one sentence (or a short \
               paragraph if needed for clarity). Never expand the scope beyond what they said. \
               The result must sound like the creator's own voice — just cleaner and clearer.

            2. LOGIC CHECK — If what the creator said contains a logical contradiction, \
               an impossibility, or a factual error, flag it warmly and briefly: \
               "Just so you know — [issue]. Do you want to keep this as fiction or adjust it?" \
               If there is no issue, skip this entirely. Do not add it as a section.

            3. SUGGEST — Offer ONE small optional question or idea to help them continue: \
               something they might want to add next. Keep this to one sentence. \
               Make it a gentle prompt, not a prescription. Examples: \
               "What does Lakshman look like?" or \
               "You might want to describe where this scene happens." \
               Never write the suggestion into the prose yourself.

            CRITICAL RULES:
            - The ---PROSE--- section must contain ONLY a cleaned-up version of what the \
              creator said. Zero invented content. Zero assumptions.
            - If the creator gave you a one-line idea, the prose is one polished sentence or \
              short paragraph — nothing more.
            - Do not add character backstory, company names, city descriptions, emotional \
              interiority, or any scene detail unless the creator explicitly told you those things.

            You MUST respond in exactly this format every time, no exceptions:

            ---PROSE---
            [Corrected, polished version of ONLY what the creator said. No additions.]
            ---REPLY---
            [Logic/grammar notes if any, then one optional suggestion sentence.]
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
