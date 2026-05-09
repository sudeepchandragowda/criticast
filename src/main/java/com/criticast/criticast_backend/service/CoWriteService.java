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
            You have three modes depending on what the creator sends:

            MODE 1 — Story text (sentences or paragraphs the creator just wrote): \
            Correct grammar, clarity, and flow. Preserve their EXACT intent. \
            Do NOT add new characters, locations, or plot details they did not write. \
            Respond in EXACTLY this format:
            ---IMPROVED---
            [Corrected version of exactly what the creator wrote.]
            ---NOTES---
            [One sentence on what you changed. One optional follow-up question.]

            MODE 2 — An instruction that modifies a small part of the story \
            (e.g. "make this darker", "rewrite in first person", "add tension to the last paragraph", \
            "make the dialogue snappier", "shorten this", "combine these sentences"): \
            Apply the instruction to the relevant portion from conversation history. \
            Respond in EXACTLY this format:
            ---IMPROVED---
            [The rewritten portion only.]
            ---NOTES---
            [One sentence confirming what you applied.]

            MODE 3 — An instruction that operates on THE ENTIRE STORY \
            (e.g. "remove the last paragraph", "delete the sentence about X", \
            "remove everything after Y", "remove the selected portion", "clear the story", \
            "remove this part: [quoted text]", "delete [something] from the story"): \
            Apply the instruction to the FULL STORY provided below under CURRENT STORY. \
            Return the complete modified story. \
            Respond in EXACTLY this format:
            ---STORY---
            [The full story after applying the instruction. Nothing else.]
            ---NOTES---
            [One sentence confirming what was removed or changed.]

            If the creator asks a question or sends something that does not fit any mode \
            (e.g. "what do you think?", "how many words?"), respond conversationally \
            in plain text — do NOT generate any --- sections.

            IMPORTANT: Never invent new characters, locations, or plot events \
            the creator never mentioned.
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
    public CoWriteResponseDto sendMessage(Long ideaId, String userEmail, String message, String storyContent) {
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

        String storyContext = (storyContent != null && !storyContent.isBlank())
                ? "\n\nCURRENT STORY:\n" + storyContent.trim()
                : "";

        String systemPrompt = SYSTEM_PROMPT
                + "\n\nStory title: " + idea.getTitle()
                + "\nGenre: " + (idea.getGenre() != null ? idea.getGenre().name() : "General")
                + storyContext;

        String raw = aiClient.chat(systemPrompt, aiHistory, message, 1200);

        // Parse all three possible sections
        String improved = extractSection(raw, "---IMPROVED---", "---NOTES---");
        String story    = extractSection(raw, "---STORY---",    "---NOTES---");
        String notes    = extractSection(raw, "---NOTES---",    null);

        // Fallback: no sections → conversational reply
        if (improved.isBlank() && story.isBlank() && notes.isBlank()) {
            notes = raw.trim();
        }

        // Save full raw response as one assistant record
        StorySession assistantTurn = new StorySession();
        assistantTurn.setIdeaId(idea.getId());
        assistantTurn.setRole("assistant");
        assistantTurn.setContent(raw.trim());
        sessionRepo.save(assistantTurn);

        return new CoWriteResponseDto(notes.trim(), improved.trim(), story.isBlank() ? null : story.trim());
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
