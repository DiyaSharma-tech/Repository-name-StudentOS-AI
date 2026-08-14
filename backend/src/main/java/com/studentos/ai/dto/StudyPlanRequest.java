package com.studentos.ai.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StudyPlanRequest(
        @NotNull(message = "availableMinutes is required")
        @Min(value = 15, message = "availableMinutes must be at least 15")
        @Max(value = 720, message = "availableMinutes must be at most 720")
        Integer availableMinutes,
        String goal) {
}
