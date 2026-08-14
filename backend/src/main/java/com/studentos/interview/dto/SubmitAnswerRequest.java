package com.studentos.interview.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubmitAnswerRequest(
        @NotBlank(message = "answerText is required")
        @Size(max = 20000, message = "answerText must be at most 20000 characters")
        String answerText,

        @NotNull(message = "answerSource is required")
        String answerSource) {
}
