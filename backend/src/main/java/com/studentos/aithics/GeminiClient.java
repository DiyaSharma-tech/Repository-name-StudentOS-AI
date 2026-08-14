package com.studentos.aithics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentos.roadmap.RoadmapMilestone;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal Gemini REST client (generativelanguage.googleapis.com). Uses
 * java.net.http.HttpClient - no extra dependencies. Responses are parsed
 * with Jackson, which is already on the classpath.
 *
 * Disabled when no API key is configured (throws AiUnavailableException so
 * callers can fall back to the deterministic generator).
 */
@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private final int timeoutSeconds;
    private final int mentorTimeoutSeconds;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public GeminiClient(@Value("${studentos.ai.gemini.api-key:}") String apiKey,
                        @Value("${studentos.ai.gemini.model:gemini-1.5-flash}") String model,
                        @Value("${studentos.ai.gemini.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
                        @Value("${studentos.ai.gemini.timeout-seconds:60}") int timeoutSeconds,
                        @Value("${studentos.ai.mentor.timeout-seconds:30}") int mentorTimeoutSeconds) {
        this.apiKey = apiKey;
        this.model = model;
        this.baseUrl = baseUrl;
        this.timeoutSeconds = timeoutSeconds;
        this.mentorTimeoutSeconds = mentorTimeoutSeconds;
    }

    /**
     * Mentor-style generation: a system instruction block plus a plain-text
     * user prompt, returned as free text (not forced JSON). Uses the mentor
     * timeout so chat requests never hang indefinitely.
     */
    public String generateText(String systemPrompt, String userPrompt) {
        if (!isEnabled()) {
            throw new AiUnavailableException("Gemini API key not configured");
        }
        try {
            String requestBody = """
                    {
                      "systemInstruction": {"parts": [{"text": %s}]},
                      "contents": [{"parts": [{"text": %s}]}],
                      "generationConfig": {
                        "temperature": 0.5
                      }
                    }""".formatted(quote(systemPrompt), quote(userPrompt));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/models/" + model + ":generateContent?key=" + apiKey))
                    .timeout(Duration.ofSeconds(mentorTimeoutSeconds))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("Gemini API returned {}: {}", response.statusCode(), truncate(response.body()));
                throw new AiUnavailableException("Gemini API returned HTTP " + response.statusCode());
            }
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
            if (text.isMissingNode() || text.asText().isBlank()) {
                throw new AiUnavailableException("Gemini returned no text content");
            }
            return text.asText();
        } catch (AiUnavailableException e) {
            throw e;
        } catch (Exception e) {
            log.error("Gemini call failed", e);
            throw new AiUnavailableException("Gemini API call failed: " + e.getMessage());
        }
    }

    public boolean isEnabled() {
        return apiKey != null && !apiKey.isBlank();
    }

    /**
     * Generates a strict-JSON roadmap. Throws AiUnavailableException when
     * the service cannot be reached, and RoadmapSpecInvalidException when
     * the model returns content that cannot be parsed.
     */
    /**
     * Sends a prompt and returns the parsed JSON object from the model
     * response. Throws AiUnavailableException when the service cannot be
     * reached or returns no parseable JSON.
     */
    public JsonNode generateJsonResponse(String prompt) {
        if (!isEnabled()) {
            throw new AiUnavailableException("Gemini API key not configured");
        }
        try {
            String requestBody = """
                    {
                      "contents": [{"parts": [{"text": %s}]}],
                      "generationConfig": {
                        "temperature": 0.4,
                        "responseMimeType": "application/json"
                      }
                    }""".formatted(quote(prompt));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/models/" + model + ":generateContent?key=" + apiKey))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("Gemini API returned {}: {}", response.statusCode(), truncate(response.body()));
                throw new AiUnavailableException("Gemini API returned HTTP " + response.statusCode());
            }
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
            if (text.isMissingNode() || text.asText().isBlank()) {
                throw new AiUnavailableException("Gemini returned no text content");
            }
            return objectMapper.readTree(extractJson(text.asText()));
        } catch (AiUnavailableException e) {
            throw e;
        } catch (Exception e) {
            log.error("Gemini call failed", e);
            throw new AiUnavailableException("Gemini API call failed: " + e.getMessage());
        }
    }

    public RoadmapSpec generateRoadmap(String prompt) {
        if (!isEnabled()) {
            throw new AiUnavailableException("Gemini API key not configured");
        }
        try {
            String requestBody = """
                    {
                      "contents": [{"parts": [{"text": %s}]}],
                      "generationConfig": {
                        "temperature": 0.4,
                        "responseMimeType": "application/json"
                      }
                    }""".formatted(quote(prompt));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/models/" + model + ":generateContent?key=" + apiKey))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("Gemini API returned {}: {}", response.statusCode(), truncate(response.body()));
                throw new AiUnavailableException("Gemini API returned HTTP " + response.statusCode());
            }
            return parseResponse(response.body());
        } catch (AiUnavailableException e) {
            throw e;
        } catch (Exception e) {
            log.error("Gemini call failed", e);
            throw new AiUnavailableException("Gemini API call failed: " + e.getMessage());
        }
    }

    private RoadmapSpec parseResponse(String body) throws Exception {
        JsonNode root = objectMapper.readTree(body);
        JsonNode text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
        if (text.isMissingNode() || text.asText().isBlank()) {
            throw new RoadmapSpecInvalidException("Gemini returned no text content");
        }
        String json = extractJson(text.asText());
        JsonNode spec = objectMapper.readTree(json);
        String title = spec.path("title").asText();
        String description = spec.path("description").asText(null);
        List<RoadmapSpec.MilestoneSpec> milestones = new ArrayList<>();
        for (JsonNode m : spec.path("milestones")) {
            RoadmapMilestone.Category category = parseEnum(RoadmapMilestone.Category.class, m.path("category").asText());
            RoadmapMilestone.Difficulty difficulty = parseEnum(RoadmapMilestone.Difficulty.class, m.path("difficulty").asText());
            String topicTitle = m.path("topicTitle").isNull() || m.path("topicTitle").asText().isBlank()
                    ? null : m.path("topicTitle").asText();
            milestones.add(new RoadmapSpec.MilestoneSpec(
                    m.path("title").asText(),
                    m.path("description").asText(),
                    category,
                    m.path("sequence").asInt(),
                    m.path("estimatedHours").asInt(),
                    difficulty,
                    topicTitle));
        }
        return new RoadmapSpec(title, description, null, null, milestones);
    }

    private static <T extends Enum<T>> T parseEnum(Class<T> type, String value) throws RoadmapSpecInvalidException {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (T constant : type.getEnumConstants()) {
            if (constant.name().equalsIgnoreCase(value)) {
                return constant;
            }
        }
        return null;
    }

    private static String extractJson(String text) {
        int first = text.indexOf('{');
        int last = text.lastIndexOf('}');
        if (first < 0 || last <= first) {
            return text;
        }
        return text.substring(first, last + 1);
    }

    private static String quote(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "") + "\"";
    }

    private static String truncate(String s) {
        return s.length() > 500 ? s.substring(0, 500) + "..." : s;
    }
}
