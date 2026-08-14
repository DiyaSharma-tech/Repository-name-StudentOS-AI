package com.studentos.classroom.dto;

public record SubjectSummaryDTO(
        Long id,
        String name,
        String code,
        String description,
        String icon,
        String difficulty,
        long topicCount,
        long completedTopics,
        int progressPercentage) {
}
