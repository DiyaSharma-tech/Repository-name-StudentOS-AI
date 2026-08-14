package com.studentos.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record SendOtpRequest(
        @NotBlank(message = "Identifier is required")
        String identifier
) {}