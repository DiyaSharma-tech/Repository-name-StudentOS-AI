package com.studentos.roadmap.dto;

import java.util.List;

public record MilestoneDetailDTO(
        Long id,
        String title,
        String description,
        String status,
        int sequence,
        String category,
        String difficulty,
        int estimatedHours,
        int progressPercentage,
        boolean completed,
        Long topicId,
        String dueDate,
        String startedAt,
        String completedAt,
        List<ResourceDTO> resources) {
}
