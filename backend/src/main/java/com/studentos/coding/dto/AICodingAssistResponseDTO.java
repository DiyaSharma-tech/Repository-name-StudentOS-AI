package com.studentos.coding.dto;

public record AICodingAssistResponseDTO(
        String action,
        String response,
        String hintLevel,
        String complexity
) {
    public AICodingAssistResponseDTO(String action, String response) {
        this(action, response, null, null);
    }
}
