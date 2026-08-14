package com.studentos.interview.dto;

import java.util.List;

/**
 * Per-answer AI evaluation, returned to the frontend right after
 * submission and later reused on the result page.
 */
public record AnswerFeedbackDTO(
        Long questionId,
        Integer questionNumber,
        String question,
        String questionType,
        String answer,
        String answerSource,
        Integer technicalScore,
        Integer communicationScore,
        Integer relevanceScore,
        Integer clarityScore,
        Integer confidenceScore,
        Integer structureScore,
        Integer overallScore,
        List<String> strengths,
        List<String> weaknesses,
        List<String> improvementSuggestions,
        String feedback) {
}
