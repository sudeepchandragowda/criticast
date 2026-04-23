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
                You are a creative writing coach. Polish the following phrase or sentence to make it \
                more vivid, compelling, and professional.

                Text to polish:
                %s

                Rules:
                - Return ONLY the improved text — nothing else
                - Keep roughly the same length (do not expand significantly)
                - Preserve the original meaning and tone
                - No explanation, no quotes around the result
                """.formatted(selection);
    }

    private String buildPrompt(String title, String genre, String content) {
        return """
                You are a creative writing coach helping pitch ideas on Criticast — a platform for \
                creative content such as short films, AI videos, web series, ad concepts, and short stories.

                The creator is pitching a %s idea titled "%s".

                Here is their draft in HTML format:
                %s

                Polish this pitch to make it more compelling, vivid, and engaging. Improve the writing \
                quality, flow, and impact while:
                - Keeping the author's original ideas and creative vision intact
                - Maintaining or enhancing the HTML structure (preserve all tags, headings, lists, etc.)
                - Making it sound confident and professional
                - Keeping it concise — do not pad with filler

                Return ONLY the improved HTML. No preamble, no explanation, no markdown code fences.
                """.formatted(genre, title, content);
    }

}
