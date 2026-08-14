package com.studentos.dashboard.dto;

import java.util.List;

public record LearningProgressDTO(
        int overallProgress,
        long completedTopics,
        long totalTopics,
        List<SubjectProgressDTO> subjects) {

    public static LearningProgressDTO empty() {
        return new LearningProgressDTO(0, 0, 0, List.of());
    }
}
