package com.studentos.aithics;

import org.springframework.http.HttpStatus;

public class AiUnavailableException extends RuntimeException {

    public AiUnavailableException(String message) {
        super(message);
    }

    public HttpStatus status() {
        return HttpStatus.SERVICE_UNAVAILABLE;
    }
}
