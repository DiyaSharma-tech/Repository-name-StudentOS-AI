package com.studentos.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeactivateAccountRequest(
        @NotBlank(message = "Password confirmation is required")
        String password,

        @Size(max = 500, message = "Reason cannot exceed 500 characters")
        String reason
) {}
