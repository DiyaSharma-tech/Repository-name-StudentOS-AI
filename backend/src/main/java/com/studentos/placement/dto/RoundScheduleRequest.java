package com.studentos.placement.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

/**
 * Schedule an interview round for an application (authorized workflow).
 */
public record RoundScheduleRequest(
        @NotBlank(message = "type is required")
        String type,

        LocalDateTime scheduledAt) {
}
