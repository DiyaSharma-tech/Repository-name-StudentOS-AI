package com.studentos.interview.dto;

import java.util.List;

public record InterviewResultDTO(
        Long interviewId,
        String title,
        String role,
        String company,
        String interviewType,
        String difficulty,
        String status,
        Integer overallScore,
        String readiness,
        Integer technicalScore,
        Integer communicationScore,
        Integer behavioralScore,
        Integer codingScore,
        List<String> strengths,
        List<String> weaknesses,
        List<String> recommendedTopics,
        List<QuestionReviewDTO> questions,
        java.time.LocalDateTime completedAt) {

    public record QuestionReviewDTO(
            Long questionId,
            int questionNumber,
            String question,
            String questionType,
            String answer,
            String answerSource,
            Integer overallScore,
            List<String> strengths,
            List<String> weaknesses,
            List<String> improvementSuggestions,
            String feedback) {
    }
}
