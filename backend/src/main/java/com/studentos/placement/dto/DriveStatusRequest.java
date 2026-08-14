package com.studentos.placement.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Drive lifecycle transition (UPCOMING -> OPEN -> CLOSED -> COMPLETED, or
 * any -> CANCELLED).
 */
public record DriveStatusRequest(
        @NotBlank(message = "status is required")
        String status) {
}
