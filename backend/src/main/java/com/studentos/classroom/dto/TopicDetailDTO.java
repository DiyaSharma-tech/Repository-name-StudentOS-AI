package com.studentos.classroom.dto;

import java.util.List;

public record TopicDetailDTO(
        Long id,
        String title,
        String description,
        String content,
        String difficulty,
        int estimatedMinutes,
        Long subjectId,
        String subjectName,
        boolean completed,
        int progressPercentage,
        List<ResourceDTO> resources) {
}
