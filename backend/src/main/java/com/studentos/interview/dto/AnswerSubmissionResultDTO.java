package com.studentos.interview.dto;

public record AnswerSubmissionResultDTO(
        AnswerFeedbackDTO feedback,
        boolean nextQuestionAvailable,
        CurrentQuestionDTO nextQuestion) {
}
