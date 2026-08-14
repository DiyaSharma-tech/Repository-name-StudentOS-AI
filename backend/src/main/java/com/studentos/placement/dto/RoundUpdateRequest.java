package com.studentos.placement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Record the outcome of a scheduled interview round (authorized workflow).
 */
public record RoundUpdateRequest(
        @NotBlank(message = "status is required")
        String status,

        @Size(max = 100, message = "result must be at most 100 characters")
        String result,

        @Size(max = 2000, message = "feedback must be at most 2000 characters")
        String feedback) {
}
