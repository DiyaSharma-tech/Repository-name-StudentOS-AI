package com.studentos.classroom.dto;

public record TopicCompletionResultDTO(
        Long topicId,
        String title,
        boolean completed,
        boolean alreadyCompleted,
        int xpEarned) {
}
