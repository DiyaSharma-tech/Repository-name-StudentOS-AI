package com.studentos.community;

import com.studentos.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CommunityRateLimiter {
    private final Map<String, Integer> usage = new ConcurrentHashMap<>();
    private final Map<String, Integer> limits;

    public CommunityRateLimiter(@Value("${studentos.community.posts.daily-limit:20}") int posts,
                                @Value("${studentos.community.comments.daily-limit:100}") int comments,
                                @Value("${studentos.community.connections.daily-limit:50}") int connections,
                                @Value("${studentos.community.mentorship.daily-limit:20}") int mentorship,
                                @Value("${studentos.community.messages.hourly-limit:300}") int messages,
                                @Value("${studentos.community.reports.daily-limit:20}") int reports) {
        this.limits = Map.of("post", posts, "comment", comments, "connection", connections,
                "mentorship", mentorship, "message", messages, "report", reports);
    }

    public void check(Long userId, String feature) {
        int limit = limits.getOrDefault(feature, 0);
        if (limit <= 0) return;
        String bucket = "message".equals(feature)
                ? LocalDateTime.now().truncatedTo(ChronoUnit.HOURS).toString()
                : LocalDate.now().toString();
        String key = userId + ":" + feature + ":" + bucket;
        int count = usage.merge(key, 1, Integer::sum);
        if (count > limit) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Rate limit reached for " + feature + ".");
        }
    }
}
