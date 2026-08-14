package com.studentos.roadmap.dto;

import java.util.List;

public record RoadmapDTO(
        Long id,
        String title,
        String description,
        String careerGoal,
        String dreamCompany,
        String status,
        int overallProgress,
        int version,
        String generatedBy,
        String createdAt,
        String completedAt,
        List<MilestoneSummaryDTO> milestones) {
}
