package com.studentos.aithics;

/**
 * Thrown when a per-user rate limit is exceeded. Maps to HTTP 429.
 */
public class RateLimitException extends RuntimeException {

    public RateLimitException(String message) {
        super(message);
    }
}
