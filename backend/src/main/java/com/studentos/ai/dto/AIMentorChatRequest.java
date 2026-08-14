package com.studentos.ai.dto;

public record AIMentorChatRequest(
        Long conversationId,
        String message,
        String contextType) {
}
