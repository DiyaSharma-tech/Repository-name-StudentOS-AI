package com.studentos.coding.exec;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentos.coding.CodingSubmission;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * Production sandbox: submits code to a Judge0-compatible execution API and
 * polls until the verdict is final. Configure with
 * studentos.ai.coding.judge0.base-url and studentos.ai.coding.judge0.api-key.
 */
@Component
@ConditionalOnProperty(name = "studentos.ai.coding.judge0.base-url")
public class Judge0Provider implements CodeExecutionProvider {

    private static final Logger log = LoggerFactory.getLogger(Judge0Provider.class);
    private static final long POLL_INTERVAL_MS = 250;
    private static final int MAX_POLLS = 240; // up to 60s

    private static final Map<String, Integer> LANGUAGE_IDS = Map.of(
            "java", 62,
            "python", 71,
            "javascript", 93);

    private final String baseUrl;
    private final String apiKey;
    private final HttpClient http;
    private final ObjectMapper mapper = new ObjectMapper();

    public Judge0Provider(@Value("${studentos.ai.coding.judge0.base-url}") String baseUrl,
                          @Value("${studentos.ai.coding.judge0.api-key:}") String apiKey) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.apiKey = apiKey;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public CodeExecutionResult execute(CodeExecutionRequest request) {
        Integer languageId = LANGUAGE_IDS.get(request.getLanguage());
        if (languageId == null) {
            return CodeExecutionResult.failure(CodingSubmission.Status.SYSTEM_ERROR,
                    "Unsupported language for execution: " + request.getLanguage());
        }
        try {
            String token = submit(request, languageId);
            JsonNode finalResult = poll(token);
            return mapVerdict(finalResult);
        } catch (Exception e) {
            log.warn("judge0 execution failed", e);
            return CodeExecutionResult.failure(CodingSubmission.Status.SYSTEM_ERROR,
                    "Execution service error: " + e.getMessage());
        }
    }

    private String submit(CodeExecutionRequest request, int languageId) throws Exception {
        Map<String, Object> body = Map.of(
                "source_code", request.getSourceCode(),
                "language_id", languageId,
                "stdin", request.getInput(),
                "cpu_time_limit", Math.max(1, request.getTimeLimitMs() / 1000.0),
                "memory_limit", Math.max(128, request.getMemoryLimitKb()));
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/submissions?base64_encoded=false&wait=false"))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .headers(authHeaders())
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();
        HttpResponse<String> response = http.send(httpRequest, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException("Judge0 submit failed: HTTP " + response.statusCode() + " " + response.body());
        }
        return mapper.readTree(response.body()).get("token").asText();
    }

    private JsonNode poll(String token) throws Exception {
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/submissions/" + token + "?base64_encoded=false"))
                .timeout(Duration.ofSeconds(30))
                .headers(authHeaders())
                .GET()
                .build();
        for (int i = 0; i < MAX_POLLS; i++) {
            HttpResponse<String> response = http.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new IllegalStateException("Judge0 poll failed: HTTP " + response.statusCode());
            }
            JsonNode node = mapper.readTree(response.body());
            int statusId = node.path("status").path("id").asInt(0);
            if (statusId >= 3) {
                return node;
            }
            Thread.sleep(POLL_INTERVAL_MS);
        }
        throw new IllegalStateException("Judge0 execution timed out while polling");
    }

    private CodeExecutionResult mapVerdict(JsonNode node) {
        int statusId = node.path("status").path("id").asInt(0);
        double timeSec = node.path("time").asDouble(0);
        Integer memoryKb = node.hasNonNull("memory") ? node.get("memory").asInt() : null;

        if (statusId == 3) {
            return CodeExecutionResult.success(node.path("stdout").asText(""),
                    (long) (timeSec * 1000.0), memoryKb);
        }
        CodingSubmission.Status status = switch (statusId) {
            case 4 -> CodingSubmission.Status.WRONG_ANSWER;
            case 5 -> CodingSubmission.Status.TIME_LIMIT;
            case 6 -> CodingSubmission.Status.COMPILATION_ERROR;
            case 15 -> CodingSubmission.Status.MEMORY_LIMIT;
            case 7, 8, 9, 10, 11, 12, 13, 14 -> CodingSubmission.Status.RUNTIME_ERROR;
            default -> CodingSubmission.Status.SYSTEM_ERROR;
        };
        String detail = node.hasNonNull("stderr") ? node.get("stderr").asText()
                : node.path("compile_output").asText("");
        CodeExecutionResult result = CodeExecutionResult.failure(status, detail);
        result.setExecutionTimeMs((long) (timeSec * 1000.0));
        result.setMemoryUsedKb(memoryKb);
        return result;
    }

    private String[] authHeaders() {
        if (apiKey != null && !apiKey.isBlank()) {
            return new String[]{"X-Auth-Token", apiKey};
        }
        return new String[0];
    }
}
