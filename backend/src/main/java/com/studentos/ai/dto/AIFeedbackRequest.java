package com.studentos.ai.dto;

import com.studentos.ai.entity.AIFeedback;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AIFeedbackRequest(
        @NotNull(message = "Rating is required")
        AIFeedback.Rating rating,

        @Size(max = 1000, message = "Comment cannot exceed 1000 characters")
        String comment
) {}
