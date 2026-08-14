package com.studentos.classroom.dto;

public record TopicSummaryDTO(
        Long id,
        String title,
        String description,
        String difficulty,
        int estimatedMinutes,
        int displayOrder,
        boolean completed,
        int progressPercentage) {
}
