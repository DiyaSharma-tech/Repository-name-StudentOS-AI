package com.studentos.ai.provider;

/**
 * Replaceable AI provider layer. The AI Mentor talks only to this
 * interface; swapping Gemini for another provider never touches services.
 */
public interface AIProvider {

    boolean isEnabled();

    /**
     * Generates a text response. The system prompt carries the mentor
     * instructions + student context; the user prompt carries the recent
     * conversation and the current (untrusted) student message.
     *
     * @throws com.studentos.aithics.AiUnavailableException when the provider
     *         cannot be reached or fails
     */
    String generate(String systemPrompt, String userPrompt);
}
