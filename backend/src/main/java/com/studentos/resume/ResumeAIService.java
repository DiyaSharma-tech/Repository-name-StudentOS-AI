package com.studentos.resume;

import com.fasterxml.jackson.databind.JsonNode;
import com.studentos.aithics.GeminiClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Optional AI supplement to the deterministic resume analysis. Produces
 * structured, validated JSON feedback. Never the sole source of truth for
 * scores; when Gemini is unavailable the analysis simply proceeds without
 * AI feedback (aiEnabled=false).
 */
@Service
public class ResumeAIService {

    private static final Logger log = LoggerFactory.getLogger(ResumeAIService.class);

    public record AiFeedback(String summaryFeedback, List<String> strengths,
                             List<String> weaknesses, List<String> suggestions) {
    }

    private final GeminiClient geminiClient;

    public ResumeAIService(GeminiClient geminiClient) {
        this.geminiClient = geminiClient;
    }

    public boolean isEnabled() {
        return geminiClient.isEnabled();
    }

    public AiFeedback analyze(String resumeText, String careerGoal, int atsScore, List<String> missingSkills) {
        if (!geminiClient.isEnabled()) {
            return null;
        }
        try {
            String truncated = resumeText == null ? "" : resumeText.substring(0, Math.min(resumeText.length(), 8000));
            String prompt = """
                    You are a professional resume coach. Analyze this resume (career goal: %s,
                    deterministic ATS score: %d/100, missing skills: %s) and give concise, actionable
                    advice. Return ONLY strict JSON with this exact shape:
                    {"summaryFeedback": "2-3 sentence overall feedback", "strengths": ["..."],
                    "weaknesses": ["..."], "suggestions": ["..."]}
                    Limit each list to 4 items; each item at most 25 words. Do not invent facts about
                    the candidate. Resume text:
                    %s""".formatted(blankTo(careerGoal, "not specified"), atsScore,
                    missingSkills == null ? "" : String.join(", ", missingSkills), truncated);
            JsonNode root = geminiClient.generateJsonResponse(prompt);
            return new AiFeedback(
                    textOf(root, "summaryFeedback"),
                    listOf(root, "strengths"),
                    listOf(root, "weaknesses"),
                    listOf(root, "suggestions"));
        } catch (Exception e) {
            log.warn("AI resume feedback unavailable: {}", e.getMessage());
            return null;
        }
    }

    private static String textOf(JsonNode root, String field) {
        JsonNode node = root.path(field);
        return node.isTextual() && !node.asText().isBlank() ? node.asText() : null;
    }

    private static List<String> listOf(JsonNode root, String field) {
        List<String> result = new ArrayList<>();
        JsonNode array = root.path(field);
        if (array.isArray()) {
            for (JsonNode item : array) {
                if (item.isTextual() && !item.asText().isBlank()) {
                    result.add(item.asText().trim());
                }
            }
        }
        return result;
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
