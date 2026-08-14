package com.studentos.ai.dto;

import java.util.List;

public record AIMentorChatResponse(
        Long conversationId,
        Long messageId,
        String role,
        String content,
        List<ActionSuggestion> suggestedActions,
        String category,
        int usageToday,
        int dailyLimit) {

    public record ActionSuggestion(String type, String label) {
    }
}
