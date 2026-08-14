package com.studentos.ai.dto;

import java.util.Map;

public record AIActionProposal(
        String actionId,
        String actionType,
        String title,
        String description,
        Map<String, Object> payload,
        boolean requiresConfirmation,
        boolean consequential
) {}
