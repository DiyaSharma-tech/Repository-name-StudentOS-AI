package com.studentos.coding.dto;

public record AICodingAssistRequestDTO(
        String action,         // "HINT", "EXPLAIN_CONCEPT", "EXPLAIN_CODE", "DEBUG"
        Long languageId,
        String sourceCode,
        String errorOutput,
        String userQuery
) {
}
