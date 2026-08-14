package com.studentos.ai.dto;

public record AIActionConfirmResponse(
        boolean success,
        String actionType,
        String message,
        Long referenceId
) {}
