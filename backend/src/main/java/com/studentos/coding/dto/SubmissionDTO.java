package com.studentos.coding.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SubmissionDTO(
        Long id,
        Long problemId,
        String problemTitle,
        String difficulty,
        String language,
        String status,
        Integer testCasesPassed,
        Integer testCasesTotal,
        Integer score,
        int xpEarned,
        Integer executionTimeMs,
        Integer memoryUsedKb,
        LocalDateTime createdAt,
        String sourceCode) {
}
