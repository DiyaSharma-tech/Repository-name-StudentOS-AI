package com.studentos.ai.provider;

import com.studentos.aithics.AiUnavailableException;
import com.studentos.aithics.GeminiClient;
import org.springframework.stereotype.Component;

/**
 * Gemini-backed AI provider. Reuses the existing GeminiClient instead of
 * creating a second integration.
 */
@Component
public class GeminiAIProvider implements AIProvider {

    private final GeminiClient geminiClient;

    public GeminiAIProvider(GeminiClient geminiClient) {
        this.geminiClient = geminiClient;
    }

    @Override
    public boolean isEnabled() {
        return geminiClient.isEnabled();
    }

    @Override
    public String generate(String systemPrompt, String userPrompt) {
        if (!isEnabled()) {
            throw new AiUnavailableException("AI Mentor is temporarily unavailable.");
        }
        return geminiClient.generateText(systemPrompt, userPrompt);
    }
}
