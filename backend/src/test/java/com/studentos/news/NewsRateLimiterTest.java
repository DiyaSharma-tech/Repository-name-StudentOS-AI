package com.studentos.news;

import com.studentos.common.ApiException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NewsRateLimiterTest {

    @Test
    void rejectsRequestsAfterWindowLimit() {
        NewsRateLimiter limiter = new NewsRateLimiter();

        limiter.check(7L, "save", 2, 60);
        limiter.check(7L, "save", 2, 60);

        assertThrows(ApiException.class, () -> limiter.check(7L, "save", 2, 60));
    }

    @Test
    void enforcesLimitAcrossConcurrentRequests() throws Exception {
        NewsRateLimiter limiter = new NewsRateLimiter();
        int requestCount = 24;
        int allowedLimit = 5;
        ExecutorService executor = Executors.newFixedThreadPool(requestCount);
        CountDownLatch ready = new CountDownLatch(requestCount);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger accepted = new AtomicInteger();
        List<Future<?>> requests = new ArrayList<>();

        try {
            for (int i = 0; i < requestCount; i++) {
                requests.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    try {
                        limiter.check(99L, "summary", allowedLimit, 60);
                        accepted.incrementAndGet();
                    } catch (ApiException rejected) {
                        // Expected once the shared limit has been reached.
                    }
                    return null;
                }));
            }

            ready.await();
            start.countDown();
            for (Future<?> request : requests) {
                request.get();
            }

            assertEquals(allowedLimit, accepted.get());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void anonymousRequestsDoNotConsumeUserBuckets() {
        NewsRateLimiter limiter = new NewsRateLimiter();

        limiter.check(null, "search", 1, 60);
        limiter.check(null, "search", 1, 60);
        limiter.check(1L, "search", 1, 60);
        assertThrows(ApiException.class, () -> limiter.check(1L, "search", 1, 60));
    }
}
