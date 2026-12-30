package com.studentos.coding.exec;

import com.studentos.common.ApiException;
import com.studentos.coding.CodingSubmission;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Orchestrates sandboxed execution of user code: rate limiting, source size
 * limit, provider selection and stdout/expected-output comparison.
 */
@Service
public class CodeExecutionService {

    public static final int MAX_SOURCE_CHARS = 100_000;
    public static final int RUNS_PER_MINUTE = 20;
    public static final int SUBMITS_PER_MINUTE = 10;
    private static final long WINDOW_MS = 60_000;

    private final List<CodeExecutionProvider> providers;
    private final Map<String, Deque<Long>> windows = new ConcurrentHashMap<>();

    public CodeExecutionService(List<CodeExecutionProvider> providers) {
        this.providers = providers;
    }

    public CodeExecutionProvider activeProvider() {
        return providers.stream().filter(CodeExecutionProvider::isAvailable).findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                        "No code execution sandbox is available."));
    }

    public void validateSource(String sourceCode) {
        if (sourceCode == null || sourceCode.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Source code is required.");
        }
        if (sourceCode.length() > MAX_SOURCE_CHARS) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Source code exceeds the " + MAX_SOURCE_CHARS + " character limit.");
        }
    }

    public void checkRateLimit(Long userId, String action, int limit) {
        String key = userId + ":" + action;
        long now = System.currentTimeMillis();
        windows.compute(key, (k, queue) -> {
            if (queue == null) queue = new ArrayDeque<>();
            while (!queue.isEmpty() && now - queue.peekFirst() >= WINDOW_MS) {
                queue.pollFirst();
            }
            if (queue.size() >= limit) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "Rate limit exceeded for " + action + ". Please try again in a minute.");
            }
            queue.addLast(now);
            return queue;
        });
    }

    public CodeExecutionResult executeSingle(CodeExecutionRequest request) {
        return activeProvider().execute(request);
    }

    /**
     * Runs one source against a list of test cases. A fatal verdict on a case
     * (compile/time/memory/runtime error) stops the remaining cases.
     */
    public ExecutionSummary runTestCases(CodeExecutionRequest baseRequest, List<String> inputs,
                                         List<String> expectedOutputs) {
        if (inputs == null || expectedOutputs == null || inputs.size() != expectedOutputs.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Test case inputs and expected outputs must be provided in matching pairs.");
        }
        if (inputs.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "At least one test case is required.");
        }

        List<CaseOutcome> outcomes = new ArrayList<>();
        long worstTimeMs = 0;
        int maxMemoryKb = 0;
        int passed = 0;
        CodingSubmission.Status overall = CodingSubmission.Status.ACCEPTED;

        for (int i = 0; i < inputs.size(); i++) {
            CodeExecutionRequest request = new CodeExecutionRequest(
                    baseRequest.getLanguage(), baseRequest.getSourceCode(),
                    inputs.get(i), baseRequest.getTimeLimitMs(), baseRequest.getMemoryLimitKb());
            CodeExecutionResult result = executeSingle(request);
            if (result.getExecutionTimeMs() != null) {
                worstTimeMs = Math.max(worstTimeMs, result.getExecutionTimeMs());
            }
            if (result.getMemoryUsedKb() != null) {
                maxMemoryKb = Math.max(maxMemoryKb, result.getMemoryUsedKb());
            }

            if (result.getStatus() != CodingSubmission.Status.ACCEPTED) {
                overall = worstOf(overall, result.getStatus());
                outcomes.add(new CaseOutcome(false, result.getStatus(), result.getOutput(),
                        expectedOutputs.get(i), result.getError()));
                if (isFatal(result.getStatus())) {
                    break;
                }
                continue;
            }

            String exp = expectedOutputs.get(i);
            boolean match = (exp == null || exp.isEmpty()) || outputsMatch(result.getOutput(), exp);
            if (match) {
                passed++;
                outcomes.add(new CaseOutcome(true, CodingSubmission.Status.ACCEPTED,
                        result.getOutput(), exp, null));
            } else {
                overall = worstOf(overall, CodingSubmission.Status.WRONG_ANSWER);
                outcomes.add(new CaseOutcome(false, CodingSubmission.Status.WRONG_ANSWER,
                        result.getOutput(), exp, null));
            }
        }

        return new ExecutionSummary(overall, passed, inputs.size(), outcomes, worstTimeMs, maxMemoryKb);
    }

    private static boolean isFatal(CodingSubmission.Status status) {
        return status == CodingSubmission.Status.COMPILATION_ERROR
                || status == CodingSubmission.Status.MEMORY_LIMIT
                || status == CodingSubmission.Status.TIME_LIMIT
                || status == CodingSubmission.Status.RUNTIME_ERROR
                || status == CodingSubmission.Status.SYSTEM_ERROR;
    }

    private static CodingSubmission.Status worstOf(CodingSubmission.Status current, CodingSubmission.Status next) {
        if (current == CodingSubmission.Status.ACCEPTED) return next;
        return severity(current) >= severity(next) ? current : next;
    }

    private static int severity(CodingSubmission.Status s) {
        return switch (s) {
            case COMPILATION_ERROR -> 6;
            case SYSTEM_ERROR -> 5;
            case MEMORY_LIMIT -> 4;
            case TIME_LIMIT -> 3;
            case RUNTIME_ERROR -> 2;
            case WRONG_ANSWER -> 1;
            default -> 0;
        };
    }

    public static boolean outputsMatch(String actual, String expected) {
        return normalize(actual).equals(normalize(expected));
    }

    private static String normalize(String s) {
        if (s == null) s = "";
        String[] lines = s.replace("\r", "").split("\n", -1);
        List<String> kept = new ArrayList<>();
        for (String line : lines) {
            String trimmed = line.stripTrailing();
            if (!kept.isEmpty() || !trimmed.isEmpty()) {
                kept.add(trimmed);
            }
        }
        while (!kept.isEmpty() && kept.get(kept.size() - 1).isEmpty()) {
            kept.remove(kept.size() - 1);
        }
        return String.join("\n", kept);
    }

    public record CaseOutcome(boolean passed, CodingSubmission.Status status, String actualOutput,
                              String expectedOutput, String error) {
    }

    public record ExecutionSummary(CodingSubmission.Status status, int passed, int total,
                                   List<CaseOutcome> outcomes, long executionTimeMs, int memoryUsedKb) {
    }
}
