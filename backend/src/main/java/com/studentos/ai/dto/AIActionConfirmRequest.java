package com.studentos.ai.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Map;

public record AIActionConfirmRequest(
        @NotBlank(message = "Action type is required")
        String actionType,

        Map<String, Object> payload
) {}
