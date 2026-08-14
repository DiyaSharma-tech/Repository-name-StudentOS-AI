package com.studentos.admin;

import com.studentos.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class AdminRateLimiter {
    private final Map<Long, ArrayDeque<Instant>> attempts = new ConcurrentHashMap<>();

    public void check(Long adminId) {
        Instant cutoff = Instant.now().minusSeconds(60);
        ArrayDeque<Instant> queue = attempts.computeIfAbsent(adminId, ignored -> new ArrayDeque<>());
        synchronized (queue) {
            while (!queue.isEmpty() && queue.peekFirst().isBefore(cutoff)) queue.removeFirst();
            if (queue.size() >= 60) throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many administrative changes. Try again shortly.");
            queue.addLast(Instant.now());
        }
    }
}
