package com.studentos.interview.dto;

import java.time.LocalDateTime;

public record InterviewDTO(
        Long id,
        String title,
        String role,
        String company,
        String interviewType,
        String difficulty,
        String status,
        Integer overallScore,
        String readiness,
        int currentQuestion,
        int totalQuestions,
        LocalDateTime completedAt,
        LocalDateTime createdAt) {
}
