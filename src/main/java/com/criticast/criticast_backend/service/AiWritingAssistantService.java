package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.AssistRequestDto;
import com.criticast.criticast_backend.dto.AssistResponseDto;
import com.criticast.criticast_backend.dto.PitchBuilderRequestDto;
import com.criticast.criticast_backend.exception.BadRequestException;

import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class AiWritingAssistantService {

    private final AiClient aiClient;

    public AiWritingAssistantService(AiClient aiClient) {
        this.aiClient = aiClient;
    }

    public AssistResponseDto polish(AssistRequestDto req) {
        if (!aiClient.isConfigured()) {
            throw new BadRequestException("AI service is not configured.");
        }

        boolean isStory = "STORY".equalsIgnoreCase(req.getCategory());
        String prompt;
        int maxTokens;
        if (req.isSelectionOnly()) {
            prompt = buildSelectionPrompt(req.getContent());
            maxTokens = 1500;
        } else if (isStory) {
            prompt = buildStoryPrompt(req.getTitle(), req.getGenre(), req.getContent());
            maxTokens = 8000;
        } else {
            prompt = buildPitchPrompt(req.getTitle(), req.getGenre(), req.getContent());
            maxTokens = 2048;
        }
        String improved = aiClient.call(prompt, maxTokens);

        // Strip markdown code fences if the model wraps the response
        if (improved.startsWith("```")) {
            improved = improved.replaceAll("^```[a-z]*\\n?", "").replaceAll("```$", "").trim();
        }

        return new AssistResponseDto(improved);
    }

    private String buildSelectionPrompt(String selection) {
        return """
                You are a pitch consultant for the Indian film and content industry. \
                Polish the following phrase or sentence so it reads like professional pitch writing \
                aimed at Indian producers, production houses, and OTT platforms \
                (Netflix India, Amazon Prime Video India, Disney+ Hotstar, ZEE5, SonyLIV, etc.).

                Preserve the author's original voice — do not sanitise their style or make it generic. \
                Make it vivid, confident, and resonant with how stories are pitched in the Indian industry.

                Text to polish:
                %s

                Rules:
                - Return ONLY the improved text — nothing else
                - Keep roughly the same length (do not expand significantly)
                - Preserve the original meaning and the author's tone
                - Use industry-appropriate language that Indian producers understand
                - No explanation, no quotes around the result
                """.formatted(selection);
    }

    private String buildStoryPrompt(String title, String genre, String content) {
        return """
                You are a professional fiction editor for the Indian literary and content market. \
                A writer on Criticast has submitted a short story titled "%s" (genre: %s) \
                for editorial polish before it is seen by scouts, publishers, and OTT adaptation teams.

                Here is their draft in HTML format:
                %s

                Polish the entire story as a professional editor would:
                - Preserve the author's original voice, narrative structure, and creative vision completely
                - Improve sentence flow, pacing, and paragraph rhythm without changing the plot or characters
                - Fix grammatical errors and awkward phrasing
                - Strengthen dialogue where it feels flat, keeping it natural and culturally authentic for the Indian context
                - Enhance vivid imagery and sensory details where they are weak, without over-writing
                - Maintain the genre tone (%s) throughout — do not soften horror, flatten comedy, or neutralise drama
                - Keep the HTML structure intact (preserve all tags, headings, paragraphs, line breaks, etc.)

                Return ONLY the fully polished HTML — the complete story, nothing cut. \
                No preamble, no explanation, no markdown code fences. \
                Do not summarise or truncate — output the entire story from beginning to end.
                """.formatted(title, genre, content, genre);
    }

    public Map<String, String> buildPitch(PitchBuilderRequestDto req) {
        if (!aiClient.isConfigured()) {
            throw new BadRequestException("AI service is not configured.");
        }
        String categoryContext = switch (req.category().toUpperCase()) {
            case "CONTENT"  -> "film, series, podcast, or creative content idea";
            case "BUSINESS" -> "business or startup concept";
            case "PRODUCT"  -> "product, app, or tool concept";
            default         -> "idea";
        };
        String prompt = """
                You are a pitch consultant for Criticast, a platform where Indian creators pitch ideas \
                to industry scouts, producers, and investors.

                A creator wants to pitch a %s. Category: %s. Genre/type: %s.

                Their raw notes:
                %s

                Transform these notes into a polished, compelling pitch. Respond in EXACTLY this format \
                with no other text:
                TITLE: [a sharp, memorable title — 3 to 8 words]
                DESCRIPTION: [150-250 word pitch with a strong hook, clear premise, market fit, and key differentiator. \
                Write for Indian producers, OTT executives, and investors. Confident and commercially compelling.]
                """.formatted(
                categoryContext,
                req.category(),
                req.genre() != null && !req.genre().isBlank() ? req.genre() : "General",
                req.notes()
        );

        String raw = aiClient.call(prompt, 600);

        String title = "";
        String description = "";
        String[] lines = raw.split("\n", -1);
        StringBuilder descBuf = new StringBuilder();
        boolean inDesc = false;

        for (String line : lines) {
            if (line.startsWith("TITLE:")) {
                title = line.substring(6).trim();
            } else if (line.startsWith("DESCRIPTION:")) {
                inDesc = true;
                String rest = line.substring(12).trim();
                if (!rest.isEmpty()) descBuf.append(rest);
            } else if (inDesc) {
                if (descBuf.length() > 0) descBuf.append("\n");
                descBuf.append(line);
            }
        }
        description = descBuf.toString().trim();

        return Map.of("title", title, "description", description);
    }

    private String buildPitchPrompt(String title, String genre, String content) {
        return """
                You are a pitch consultant for the Indian film and content industry, helping creators \
                on Criticast — a platform where writers, filmmakers, and creators pitch ideas to \
                producers, scouts, and production houses across India.

                The creator is pitching a %s idea titled "%s".

                Here is their draft in HTML format:
                %s

                Polish this pitch so it reads like a professional submission to Indian producers \
                and OTT platforms (Netflix India, Amazon Prime Video India, Disney+ Hotstar, \
                ZEE5, SonyLIV, theatrical production houses, ad agencies, etc.).

                Rewrite while:
                - Preserving the author's original voice, story, and creative vision — do not flatten their style
                - Using the language and framing that resonates with Indian industry decision-makers
                - Making it vivid, confident, and commercially compelling
                - Reflecting genre conventions as understood in the Indian market (e.g. %s sensibilities)
                - Maintaining or enhancing the HTML structure (preserve all tags, headings, lists, etc.)
                - Keeping it concise — do not pad with filler

                Return ONLY the improved HTML. No preamble, no explanation, no markdown code fences.
                """.formatted(genre, title, content, genre);
    }

}
