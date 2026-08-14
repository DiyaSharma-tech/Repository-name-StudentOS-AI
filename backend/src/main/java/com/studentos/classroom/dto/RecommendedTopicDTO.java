package com.studentos.classroom.dto;

public record RecommendedTopicDTO(
        Long topicId,
        Long subjectId,
        String subjectName,
        String topicTitle,
        String reason) {
}
