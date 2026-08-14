package com.studentos.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AIAssistantChatRequest(
        @NotBlank(message = "Message cannot be blank")
        @Size(max = 4000, message = "Message exceeds maximum 4000 characters")
        String message,

        Long conversationId,
        String intent
) {}
