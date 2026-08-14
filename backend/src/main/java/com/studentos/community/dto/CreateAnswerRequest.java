package com.studentos.community.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateAnswerRequest(
        @NotBlank(message = "Answer content cannot be blank")
        @Size(max = 10000, message = "Answer cannot exceed 10000 characters")
        String content
) {}
