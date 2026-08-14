package com.studentos.interview.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-user sliding-window rate limiting for AI generation in the mock
 * interview module. Lightweight in-memory implementation - acceptable for
 * this app's scale; documented as a production limitation.
 */
@Service
public class InterviewRateLimitService {

    private static final long CLEANUP_INTERVAL_MILLIS = 60_000;

    private final int maxRequests;
    private final long windowMillis;
    private final Map<Long, Deque<Long>> windows = new ConcurrentHashMap<>();
    private volatile long lastCleanup = System.currentTimeMillis();

    public InterviewRateLimitService(
            @Value("${studentos.interview.rate-limit.max:25}") int maxRequests,
            @Value("${studentos.interview.rate-limit.window-seconds:3600}") long windowSeconds) {
        this.maxRequests = Math.max(1, maxRequests);
        this.windowMillis = Math.max(1, windowSeconds) * 1000L;
    }

    /**
     * Records a request; returns the number of requests in the window
     * (including this one). Returns -1 when the limit is exceeded.
     */
    public int record(Long userId) {
        cleanupIfNeeded();
        long now = Instant.now().toEpochMilli();
        Deque<Long> deque = windows.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst() <= now - windowMillis) {
                deque.pollFirst();
            }
            if (deque.size() >= maxRequests) {
                return -1;
            }
            deque.addLast(now);
            return deque.size();
        }
    }

    public int remaining(Long userId) {
        long now = Instant.now().toEpochMilli();
        Deque<Long> deque = windows.get(userId);
        if (deque == null) {
            return maxRequests;
        }
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst() <= now - windowMillis) {
                deque.pollFirst();
            }
            return Math.max(0, maxRequests - deque.size());
        }
    }

    private void cleanupIfNeeded() {
        long now = System.currentTimeMillis();
        if (now - lastCleanup < CLEANUP_INTERVAL_MILLIS) {
            return;
        }
        lastCleanup = now;
        long cutoff = now - windowMillis;
        windows.entrySet().removeIf(e -> {
            synchronized (e.getValue()) {
                return e.getValue().isEmpty() || e.getValue().peekLast() <= cutoff;
            }
        });
    }
}
