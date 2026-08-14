package com.studentos.news;

import com.studentos.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * In-memory sliding-window rate limiter for news operations.
 */
@Component
public class NewsRateLimiter {

    private final ConcurrentHashMap<String, ConcurrentLinkedQueue<Long>> actions = new ConcurrentHashMap<>();

    public void check(Long userId, String action, int maxAllowed, long windowSeconds) {
        if (userId == null) return;
        String key = userId + ":" + action;
        long now = System.currentTimeMillis();
        long cutoff = now - (windowSeconds * 1000L);

        ConcurrentLinkedQueue<Long> timestamps = actions.computeIfAbsent(key, k -> new ConcurrentLinkedQueue<>());

        while (!timestamps.isEmpty() && timestamps.peek() < cutoff) {
            timestamps.poll();
        }

        if (timestamps.size() >= maxAllowed) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many requests for " + action + ". Please try again in a few moments.");
        }

        timestamps.add(now);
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
