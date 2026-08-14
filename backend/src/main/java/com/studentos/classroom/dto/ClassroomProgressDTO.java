package com.studentos.classroom.dto;

import java.util.List;

public record ClassroomProgressDTO(
        int overallProgress,
        long completedTopics,
        long totalTopics,
        List<ClassroomSubjectProgressDTO> subjects) {
}
