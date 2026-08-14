package com.studentos.interview.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateInterviewRequest(
        @NotNull(message = "interviewType is required")
        String interviewType,

        @NotBlank(message = "role is required")
        @Size(max = 200, message = "role must be at most 200 characters")
        String role,

        @Size(max = 200, message = "company must be at most 200 characters")
        String company,

        @NotNull(message = "difficulty is required")
        String difficulty,

        @NotNull(message = "numberOfQuestions is required")
        @Min(value = 5, message = "numberOfQuestions must be at least 5")
        @Max(value = 20, message = "numberOfQuestions must be at most 20")
        Integer numberOfQuestions) {
}
