package com.studentos.roadmap.dto;

public record RoadmapProgressDTO(
        boolean hasRoadmap,
        int overallProgress,
        long completedMilestones,
        long totalMilestones,
        MilestoneSummaryDTO currentMilestone) {

    public static RoadmapProgressDTO empty() {
        return new RoadmapProgressDTO(false, 0, 0, 0, null);
    }
}
