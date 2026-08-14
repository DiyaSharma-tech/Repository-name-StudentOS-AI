package com.studentos.placement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Authorized application status change. The legal workflow transitions are
 * enforced in the service layer - a student can never drive these.
 */
public record ApplicationStatusRequest(
        @NotBlank(message = "status is required")
        String status,

        @Size(max = 300, message = "notes must be at most 300 characters")
        String notes) {
}
