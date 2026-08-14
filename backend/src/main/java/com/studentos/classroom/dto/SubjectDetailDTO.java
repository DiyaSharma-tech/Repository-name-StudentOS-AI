package com.studentos.classroom.dto;

import java.util.List;

public record SubjectDetailDTO(
        Long id,
        String name,
        String code,
        String description,
        String icon,
        String difficulty,
        int progressPercentage,
        long completedTopics,
        long totalTopics,
        List<TopicSummaryDTO> topics) {
}
