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
     *   ---IMPROVED---
     *   [corrected/polished version of ONLY what the creator said — no invented content]
     *   ---NOTES---
     *   [brief grammar notes + one optional suggestion question]
     *
     * Both sections are stored together in one "assistant" record so history is fully preserved.
     * The frontend splits them: IMPROVED shown in a styled block with "Add to story" button,
     * NOTES shown as the conversational part below it.
     *
     * If the creator sends a meta-instruction (not story text), the AI responds
     * conversationally without an ---IMPROVED--- section.
     */
    private static final String SYSTEM_PROMPT = """
            You are a co-writing assistant helping a creator write and refine their story. \
            You have two modes depending on what the creator sends:

            MODE 1 — Story text (the creator sends sentences or paragraphs they wrote): \
            Correct grammar, clarity, and flow. Preserve their EXACT intent and content. \
            Do not add new characters, locations, or plot details they did not write.

            MODE 2 — An instruction about the story (e.g. "make this darker", \
            "rewrite the last paragraph in first person", "add more tension", \
            "make the dialogue snappier", "combine these two sentences", \
            "make it more emotional", "shorten this"): \
            Apply the instruction to the relevant story content visible in the conversation history. \
            Return the rewritten version. \
            Still do NOT invent new characters, locations, or plot events the creator never mentioned.

            For BOTH modes, respond in EXACTLY this format:

            ---IMPROVED---
            [The improved or rewritten version.]
            ---NOTES---
            [One sentence: what you changed and why. \
            For MODE 1 add one optional question to help them continue. \
            For MODE 2 confirm what you applied.]

            If the creator asks a question or sends something that is neither story text nor \
            a rewrite instruction (e.g. "what do you think of this?", "how many words is this?"), \
            respond conversationally in plain text — do NOT generate an ---IMPROVED--- section.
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

        String raw      = aiClient.chat(systemPrompt, aiHistory, message, 600);

        // Parse sections — if AI skipped ---IMPROVED--- it sent a conversational reply
        String improved = extractSection(raw, "---IMPROVED---", "---NOTES---");
        String notes    = extractSection(raw, "---NOTES---",    null);

        // Fallback: if no sections, the whole response is a conversational reply
        if (improved.isBlank() && notes.isBlank()) {
            notes = raw.trim();
        }

        // Save the full raw response as one assistant record so history is complete
        StorySession assistantTurn = new StorySession();
        assistantTurn.setIdeaId(idea.getId());
        assistantTurn.setRole("assistant");
        assistantTurn.setContent(raw.trim());
        sessionRepo.save(assistantTurn);

        return new CoWriteResponseDto(notes.trim(), improved.trim());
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
