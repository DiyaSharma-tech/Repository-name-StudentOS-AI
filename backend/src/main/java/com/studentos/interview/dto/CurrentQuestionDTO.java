package com.studentos.interview.dto;

/**
 * The only question data the frontend may see during a live session.
 * Never contains expected concepts or evaluation rubrics.
 */
public record CurrentQuestionDTO(
        Long interviewId,
        int questionNumber,
        int totalQuestions,
        String question,
        String type,
        String difficulty,
        String topic,
        Long problemId,
        String problemTitle,
        String problemDescription,
        String sampleInput,
        String sampleOutput,
        String starterCode) {
}
