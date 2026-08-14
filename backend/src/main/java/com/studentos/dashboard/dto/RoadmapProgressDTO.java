package com.studentos.dashboard.dto;

import java.util.List;

public record RoadmapProgressDTO(
        boolean hasRoadmap,
        String roadmapName,
        int overallProgress,
        long completedMilestones,
        long totalMilestones,
        RoadmapMilestoneDTO currentMilestone,
        RoadmapMilestoneDTO nextMilestone,
        List<RoadmapMilestoneDTO> milestones) {

    public static RoadmapProgressDTO empty() {
        return new RoadmapProgressDTO(false, null, 0, 0, 0, null, null, List.of());
    }
}
