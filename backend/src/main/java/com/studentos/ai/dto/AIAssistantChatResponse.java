package com.studentos.ai.dto;

import java.util.List;

public record AIAssistantChatResponse(
        Long conversationId,
        Long messageId,
        String role,
        String message,
        String intent,
        List<AIActionProposal> actions,
        List<AIEntityReference> references,
        int usageToday,
        int dailyLimit
) {}
