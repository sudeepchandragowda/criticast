package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.AssistRequestDto;
import com.criticast.criticast_backend.dto.AssistResponseDto;
import com.criticast.criticast_backend.exception.BadRequestException;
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

        String prompt = req.isSelectionOnly()
                ? buildSelectionPrompt(req.getContent())
                : buildPrompt(req.getTitle(), req.getGenre(), req.getContent());
        int maxTokens = req.isSelectionOnly() ? 1500 : 2048;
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

    private String buildPrompt(String title, String genre, String content) {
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
