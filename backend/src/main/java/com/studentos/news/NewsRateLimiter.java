package com.studentos.news;

import com.studentos.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sliding-window rate limiter for news operations.
 * Each key is updated atomically so concurrent requests cannot bypass the limit.
 */
@Component
public class NewsRateLimiter {

    private static final long IDLE_RETENTION_MILLIS = 10 * 60 * 1000L;

    private record Window(ArrayDeque<Long> timestamps, long lastAccessMillis) {}

    private final ConcurrentHashMap<String, Window> actions = new ConcurrentHashMap<>();

    public void check(Long userId, String action, int maxAllowed, long windowSeconds) {
        if (userId == null) return;
        if (maxAllowed < 1 || windowSeconds < 1) {
            throw new IllegalArgumentException("Rate limit and window must be positive");
        }

        String key = userId + ":" + action;
        long now = System.currentTimeMillis();
        long cutoff = now - Math.multiplyExact(windowSeconds, 1000L);

        actions.compute(key, (ignored, current) -> {
            ArrayDeque<Long> timestamps = current == null
                    ? new ArrayDeque<>()
                    : new ArrayDeque<>(current.timestamps());

            while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
                timestamps.removeFirst();
            }

            if (timestamps.size() >= maxAllowed) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "Too many requests for " + action + ". Please try again in a few moments.");
            }

            timestamps.addLast(now);
            return new Window(timestamps, now);
        });
    }

    /**
     * Remove idle user/action buckets to prevent unbounded key retention.
     */
    @Scheduled(fixedDelay = 300000)
    public void evictIdleWindows() {
        long idleBefore = System.currentTimeMillis() - IDLE_RETENTION_MILLIS;
        actions.forEach((key, window) -> {
            if (window.lastAccessMillis() < idleBefore) {
                actions.remove(key, window);
            }
        });
    }

    public void check(Long userId, String action) {
        int max = switch (action) {
            case "summary" -> 20;
            case "recommend" -> 100;
            case "search" -> 120;
            case "save" -> 60;
            default -> 100;
        };
        check(userId, action, max, 60);
    }
}
