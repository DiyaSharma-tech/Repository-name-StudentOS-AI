package com.studentos.ai.provider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Assembles the AI provider failover chain. The order comes from
 * studentos.ai.mentor.providers (comma-separated ids, highest priority
 * first); providers without an API key are skipped at call time.
 *
 * Example: studentos.ai.mentor.providers=openai,groq,openrouter,gemini
 */
@Configuration
public class AIProviderConfig {

    private static final Logger log = LoggerFactory.getLogger(AIProviderConfig.class);

    @Bean
    @Primary
    public AIProvider aiProvider(GeminiAIProvider geminiAIProvider,
                                 @Value("${studentos.ai.mentor.providers:openai,groq,openrouter,gemini}") String order,
                                 @Value("${studentos.ai.provider.openai.api-key:}") String openaiKey,
                                 @Value("${studentos.ai.provider.openai.base-url:https://api.openai.com/v1}") String openaiBaseUrl,
                                 @Value("${studentos.ai.provider.openai.model:gpt-4o-mini}") String openaiModel,
                                 @Value("${studentos.ai.provider.openai.timeout-seconds:45}") int openaiTimeout,
                                 @Value("${studentos.ai.provider.groq.api-key:}") String groqKey,
                                 @Value("${studentos.ai.provider.groq.base-url:https://api.groq.com/openai/v1}") String groqBaseUrl,
                                 @Value("${studentos.ai.provider.groq.model:llama-3.3-70b-versatile}") String groqModel,
                                 @Value("${studentos.ai.provider.groq.timeout-seconds:45}") int groqTimeout,
                                 @Value("${studentos.ai.provider.openrouter.api-key:}") String openrouterKey,
                                 @Value("${studentos.ai.provider.openrouter.base-url:https://openrouter.ai/api/v1}") String openrouterBaseUrl,
                                 @Value("${studentos.ai.provider.openrouter.model:meta-llama/llama-3.3-70b-instruct:free}") String openrouterModel,
                                 @Value("${studentos.ai.provider.openrouter.timeout-seconds:45}") int openrouterTimeout) {
        Map<String, AIProvider> byId = new LinkedHashMap<>();
        byId.put("openai", new OpenAICompatibleAIProvider("openai", openaiKey, openaiBaseUrl, openaiModel, openaiTimeout));
        byId.put("groq", new OpenAICompatibleAIProvider("groq", groqKey, groqBaseUrl, groqModel, groqTimeout));
        byId.put("openrouter", new OpenAICompatibleAIProvider("openrouter", openrouterKey,
                openrouterBaseUrl, openrouterModel, openrouterTimeout));
        byId.put("gemini", geminiAIProvider);

        List<AIProvider> chain = new ArrayList<>();
        for (String id : order.split(",")) {
            String trimmed = id.trim();
            AIProvider provider = byId.get(trimmed);
            if (provider == null) {
                log.warn("Unknown AI provider id '{}' in studentos.ai.mentor.providers, ignoring", trimmed);
            } else {
                chain.add(provider);
            }
        }
        if (chain.isEmpty()) {
            log.warn("No valid AI providers configured, defaulting to Gemini");
            chain.add(geminiAIProvider);
        }
        return new FailoverAIProvider(chain);
    }
}