package com.studentos.coding.dto;

public record RunRequestDTO(Long languageId, String sourceCode, String customInput) {
    public RunRequestDTO(Long languageId, String sourceCode) {
        this(languageId, sourceCode, null);
    }
}
