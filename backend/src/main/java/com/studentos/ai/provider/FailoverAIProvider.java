package com.studentos.ai.provider;

import com.studentos.aithics.AiUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Tries the configured providers in priority order (e.g. Groq first, then
 * OpenRouter, then Gemini) and falls through to the next one whenever one
 * fails - rate limits, quota exhaustion or outages included. Only when every
 * provider fails does it surface a 503.
 */
public class FailoverAIProvider implements AIProvider {

    private static final Logger log = LoggerFactory.getLogger(FailoverAIProvider.class);

    private final List<AIProvider> providers;

    public FailoverAIProvider(List<AIProvider> providers) {
        this.providers = providers;
    }

    @Override
    public boolean isEnabled() {
        return providers.stream().anyMatch(AIProvider::isEnabled);
    }

    @Override
    public String generate(String systemPrompt, String userPrompt) {
        AiUnavailableException lastFailure = null;
        int attempted = 0;
        for (AIProvider provider : providers) {
            if (!provider.isEnabled()) {
                continue;
            }
            attempted++;
            try {
                return provider.generate(systemPrompt, userPrompt);
            } catch (AiUnavailableException e) {
                lastFailure = e;
                log.warn("AI provider attempt {} failed: {}", attempted, e.getMessage());
            }
        }
        if (lastFailure == null) {
            throw new AiUnavailableException("No AI provider is configured. Add an API key in application.properties.");
        }
        throw new AiUnavailableException("All " + attempted + " AI provider(s) are unavailable right now: "
                + lastFailure.getMessage());
    }
}