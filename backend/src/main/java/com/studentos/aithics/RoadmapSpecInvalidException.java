package com.studentos.aithics;

import org.springframework.http.HttpStatus;

/**
 * Raised when the AI returned content that cannot be turned into a valid
 * roadmap spec (unparseable JSON, wrong shape). The caller must NOT save a
 * partial roadmap - it fails the request.
 */
public class RoadmapSpecInvalidException extends RuntimeException {

    public RoadmapSpecInvalidException(String message) {
        super(message);
    }

    public HttpStatus status() {
        return HttpStatus.UNPROCESSABLE_ENTITY;
    }
}
