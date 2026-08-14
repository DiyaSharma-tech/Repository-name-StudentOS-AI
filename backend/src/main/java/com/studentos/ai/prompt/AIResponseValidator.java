package com.studentos.ai.prompt;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentos.ai.dto.AIMentorChatResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses and validates the AI provider's structured reply. The AI output is
 * never trusted: the answer must exist, the category must be one of the
 * known types, and action types are checked against a fixed whitelist so the
 * model can never inject navigation targets (javascript:, arbitrary URLs).
 */
@Component
public class AIResponseValidator {
    private static final Logger log = LoggerFactory.getLogger(AIResponseValidator.class);

    private static final int MAX_ACTIONS = 3;
    private static final Set<String> ALLOWED_ACTION_TYPES = Set.of(
            "OPEN_ROADMAP", "OPEN_CODING", "OPEN_RESUME", "OPEN_CLASSROOM",
            "OPEN_DASHBOARD", "OPEN_PROFILE", "START_INTERVIEW");
    private static final Set<String> ALLOWED_CATEGORIES = Set.of(
            "GENERAL", "CAREER", "STUDY", "CODING", "RESUME", "ROADMAP", "PLACEMENT");
    private static final Pattern JSON_OBJECT = Pattern.compile("\\{.*}", Pattern.DOTALL);
    private static final String FALLBACK_ANSWER =
            "I'm sorry, I couldn't generate a response right now. Please try again.";

    private final ObjectMapper objectMapper = new ObjectMapper();

    public ParsedReply parse(String raw) {
        String answer = raw == null ? "" : raw.trim();
        List<AIMentorChatResponse.ActionSuggestion> actions = List.of();
        String category = "GENERAL";
        if (!answer.isEmpty()) {
            Matcher matcher = JSON_OBJECT.matcher(answer);
            if (matcher.find()) {
                try {
                    JsonNode root = objectMapper.readTree(matcher.group());
                    if (root.has("answer")) {
                        answer = root.path("answer").asText();
                    }
                    actions = parseActions(root.path("actions"));
                    String c = root.path("category").asText();
                    if (ALLOWED_CATEGORIES.contains(c)) {
                        category = c;
                    }
                } catch (Exception e) {
                    log.debug("AI reply was not valid JSON, using raw text", e);
                }
            }
        }
        if (answer == null || answer.isBlank()) {
            answer = FALLBACK_ANSWER;
        }
        return new ParsedReply(answer, actions, category);
    }

    private List<AIMentorChatResponse.ActionSuggestion> parseActions(JsonNode actionsNode) {
        if (!actionsNode.isArray()) {
            return List.of();
        }
        List<AIMentorChatResponse.ActionSuggestion> result = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (JsonNode action : actionsNode) {
            String type = action.path("type").asText();
            String label = action.path("label").asText();
            if (!ALLOWED_ACTION_TYPES.contains(type) || label.isBlank() || seen.contains(type)) {
                continue;
            }
            seen.add(type);
            result.add(new AIMentorChatResponse.ActionSuggestion(type, label));
            if (result.size() >= MAX_ACTIONS) {
                break;
            }
        }
        return result;
    }

    public record ParsedReply(String answer, List<AIMentorChatResponse.ActionSuggestion> actions, String category) {
    }
}