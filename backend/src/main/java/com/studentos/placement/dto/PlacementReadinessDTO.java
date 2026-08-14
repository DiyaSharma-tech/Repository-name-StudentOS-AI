package com.studentos.placement.dto;

import java.util.List;

/**
 * Deterministic placement readiness. Computed by PlacementReadinessService
 * from the existing modules (resume/ATS, coding arena, mock interviews,
 * skills, roadmap, projects, consistency). The AI never computes this.
 */
public record PlacementReadinessDTO(
        boolean available,
        int overallScore,
        int resumeScore,
        int codingScore,
        int interviewScore,
        int skillsScore,
        int roadmapScore,
        int projectsScore,
        int consistencyScore,
        List<String> strongAreas,
        List<String> improvementAreas,
        String summaryNote) {

    public static PlacementReadinessDTO unavailable() {
        return new PlacementReadinessDTO(false, 0, 0, 0, 0, 0, 0, 0, 0, List.of(), List.of(), null);
    }
}
