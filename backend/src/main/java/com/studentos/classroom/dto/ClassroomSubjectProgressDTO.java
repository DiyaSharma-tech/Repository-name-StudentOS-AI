package com.studentos.classroom.dto;

public record ClassroomSubjectProgressDTO(
        Long subjectId,
        String subjectName,
        long completedTopics,
        long totalTopics,
        int progressPercentage) {
}
