package com.studentos.opportunity;

import com.studentos.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-student daily rate limits for opportunity operations (section 73).
 * In-memory day-scoped counters (like the Part 9 interview limiter);
 * limits are configurable and enforced before AI-backed and write calls.
 */
@Component
public class OpportunityRateLimiter {

    private final Map<String, Integer> usage = new ConcurrentHashMap<>();
    private final Map<String, Integer> limits;

    public OpportunityRateLimiter(
            @Value("${studentos.opportunity.analysis.daily-limit:30}") int analysisLimit,
            @Value("${studentos.opportunity.apply.daily-limit:20}") int applyLimit,
            @Value("${studentos.opportunity.recommended.daily-limit:200}") int recommendedLimit) {
        limits = Map.of("analyze", analysisLimit, "apply", applyLimit, "recommended", recommendedLimit);
    }

    /** Throws 429 when the user has exhausted the daily allowance. */
    public void check(Long userId, String feature) {
        String key = key(userId, feature);
        int limit = limits.getOrDefault(feature, 0);
        if (limit <= 0) return;
        int count = usage.merge(key, 1, Integer::sum);
        if (count > limit) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Daily limit reached for " + feature + " (" + limit + "/day). Try again tomorrow.");
        }
    }

    private static String key(Long userId, String feature) {
        return userId + ":" + feature + ":" + LocalDate.now();
    }
}
