package com.studentos.ai.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentos.aithics.AiUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * OpenAI-compatible chat provider, so any free OpenAI-compatible endpoint
 * works without new code - Groq (free tier), OpenRouter (:free models),
 * Cerebras, Together, local vLLM/Ollama servers, etc.
 *
 * Talks to POST {baseUrl}/chat/completions with the standard
 * system/user message shape. Disabled when no API key or model is set.
 */
public class OpenAICompatibleAIProvider implements AIProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenAICompatibleAIProvider.class);

    private final String name;
    private final String apiKey;
    private final String baseUrl;
    private final String model;
    private final int timeoutSeconds;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public OpenAICompatibleAIProvider(String name, String apiKey, String baseUrl, String model, int timeoutSeconds) {
        this.name = name;
        this.apiKey = apiKey;
        this.baseUrl = baseUrl.endsWith("/")
                ? baseUrl.substring(0, baseUrl.length() - 1)
                : baseUrl;
        this.model = model;
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public boolean isEnabled() {
        return apiKey != null && !apiKey.isBlank()
                && model != null && !model.isBlank()
                && baseUrl != null && !baseUrl.isBlank();
    }

    @Override
    public String generate(String systemPrompt, String userPrompt) {
        if (!isEnabled()) {
            throw new AiUnavailableException(name + " provider is not configured");
        }
        try {
            String requestBody = """
                    {
                      "model": %s,
                      "messages": [
                        {"role": "system", "content": %s},
                        {"role": "user", "content": %s}
                      ],
                      "temperature": 0.5
                    }""".formatted(quote(model), quote(systemPrompt), quote(userPrompt));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("{} returned {}: {}", name, response.statusCode(), truncate(response.body()));
                throw new AiUnavailableException(name + " returned HTTP " + response.statusCode());
            }
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            if (content.isMissingNode() || content.asText().isBlank()) {
                throw new AiUnavailableException(name + " returned no text content");
            }
            return content.asText();
        } catch (AiUnavailableException e) {
            throw e;
        } catch (Exception e) {
            log.error("{} call failed", name, e);
            throw new AiUnavailableException(name + " call failed: " + e.getMessage());
        }
    }

    private static String quote(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "") + "\"";
    }

    private static String truncate(String s) {
        return s.length() > 500 ? s.substring(0, 500) + "..." : s;
    }
}