package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.AiCriticResponseDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.enums.IdeaCategory;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.IdeaRepository;
import org.springframework.stereotype.Service;

@Service
public class AiCriticService {

    private final AiClient aiClient;
    private final IdeaRepository ideaRepository;

    public AiCriticService(AiClient aiClient, IdeaRepository ideaRepository) {
        this.aiClient = aiClient;
        this.ideaRepository = ideaRepository;
    }

    public AiCriticResponseDto critique(Long ideaId) {
        if (!aiClient.isConfigured()) {
            throw new BadRequestException("AI service is not configured.");
        }

        Idea idea = ideaRepository.findById(ideaId)
                .orElseThrow(() -> new NotFoundException("Idea not found"));

        String title = idea.getTitle();
        String genre = idea.getGenre() != null ? idea.getGenre().name() : "GENERAL";
        String category = idea.getCategory() != null ? idea.getCategory().name() : "CONTENT";
        boolean isStory = idea.getCategory() == IdeaCategory.STORY;
        String rawDesc = idea.getDescription() != null
                ? idea.getDescription().replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim()
                : "";
        String description = rawDesc.isEmpty() ? "(no description provided — only the title exists)" : rawDesc;

        String harshCritic = aiClient.call(
                isStory ? buildLiteraryCriticPrompt(title, genre, description)
                        : buildHarshCriticPrompt(title, genre, category, description), 200);
        String producer = aiClient.call(
                isStory ? buildPublisherPrompt(title, genre, description)
                        : buildProducerPrompt(title, genre, category, description), 200);
        String investor = aiClient.call(
                isStory ? buildAdaptationScoutPrompt(title, genre, description)
                        : buildInvestorPrompt(title, genre, category, description), 200);

        return new AiCriticResponseDto(harshCritic.trim(), producer.trim(), investor.trim());
    }

    // ── Pitch / Idea prompts ───────────────────────────────────────────────────

    private String buildHarshCriticPrompt(String title, String genre, String category, String description) {
        return """
                You are a notoriously harsh film and content critic with decades of experience in the Indian \
                entertainment industry. You have seen every cliché, every lazy premise, every half-baked idea.

                A creator is pitching a %s idea titled "%s" in the %s category:
                %s

                Give your honest, blunt critique. Point out weaknesses, clichés, gaps, and what would make \
                an experienced Indian producer roll their eyes. Be direct but constructive — end with one \
                specific thing they must fix before this idea is ready.

                2–3 SHORT sentences, under 60 words. No preamble. Start directly with your critique. If there is almost no content, say so bluntly in one sentence.
                """.formatted(genre, title, category, description);
    }

    private String buildProducerPrompt(String title, String genre, String category, String description) {
        return """
                You are an experienced Indian content producer who has worked with Netflix India, \
                Amazon Prime Video India, and major Bollywood production houses. You evaluate ideas \
                for commercial viability, audience fit, and production feasibility.

                A creator is pitching a %s idea titled "%s" in the %s category:
                %s

                Evaluate this from a producer's lens: Is there an audience for this? Which platform \
                would pick it up? What's the production challenge? What's the commercial opportunity?

                2–3 SHORT sentences, under 60 words. No preamble. Start directly with your assessment. If there is almost no content, say so bluntly in one sentence.
                """.formatted(genre, title, category, description);
    }

    private String buildInvestorPrompt(String title, String genre, String category, String description) {
        return """
                You are an investor and entertainment entrepreneur who backs content IP in the Indian \
                market. You think about scalability, IP value, franchise potential, and return on investment.

                A creator is pitching a %s idea titled "%s" in the %s category:
                %s

                Evaluate this from an investor's perspective: What is the IP potential? Can this scale \
                into a franchise, merchandise, or multi-platform property? What is the risk and what \
                would make you write the cheque?

                2–3 SHORT sentences, under 60 words. No preamble. Start directly with your assessment. If there is almost no content, say so bluntly in one sentence.
                """.formatted(genre, title, category, description);
    }

    // ── Short story prompts ───────────────────────────────────────────────────

    private String buildLiteraryCriticPrompt(String title, String genre, String description) {
        return """
                You are a sharp literary critic and fiction editor who has reviewed thousands of short \
                stories across Indian literary journals, Hachette India, and Pan Macmillan India. \
                You are known for being precise and unsparing.

                A writer has published a %s short story titled "%s":
                %s

                Critique the craft: Does the opening hook? Is the voice distinctive? Are there pacing \
                problems, clichés, or weak character work? What is the single most important thing this \
                writer must fix to make this story publishable?

                2–3 SHORT sentences, under 60 words. No preamble. Start directly with your critique. If there is almost no content, say so bluntly in one sentence.
                """.formatted(genre, title, description);
    }

    private String buildPublisherPrompt(String title, String genre, String description) {
        return """
                You are a commissioning editor at a leading Indian literary publisher (Juggernaut, \
                HarperCollins India, or Penguin India). You evaluate short fiction for anthology \
                collections, digital publications, and debut collections.

                A writer has submitted a %s short story titled "%s":
                %s

                Assess this from a publisher's perspective: Is this story anthology-worthy? \
                Which readership would connect with it? Does it have a strong enough voice and premise \
                to stand alongside published Indian fiction? What would make you include it in a collection?

                2–3 SHORT sentences, under 60 words. No preamble. Start directly with your assessment. If there is almost no content, say so bluntly in one sentence.
                """.formatted(genre, title, description);
    }

    private String buildAdaptationScoutPrompt(String title, String genre, String description) {
        return """
                You are a story scout and IP acquisition executive for a major Indian OTT platform \
                (Netflix India, Amazon Prime Video, or Hotstar Specials). You look for short stories \
                with strong adaptation potential — compelling premise, visual storytelling, and \
                emotional resonance that translates to screen.

                A writer has published a %s short story titled "%s":
                %s

                Evaluate this as adaptation material: Is the core premise strong enough for a short \
                film or web series episode? What is visually compelling about this story? What would \
                need to be developed further for a screen adaptation? Would you flag this for your team?

                2–3 SHORT sentences, under 60 words. No preamble. Start directly with your assessment. If there is almost no content, say so bluntly in one sentence.
                """.formatted(genre, title, description);
    }
}
