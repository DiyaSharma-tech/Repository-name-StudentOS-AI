package com.studentos.aithics;

import com.studentos.roadmap.RoadmapMilestone;

import java.util.List;

/**
 * Validated structure produced by either the Gemini client or the
 * deterministic fallback generator. Never persisted as-is: RoadmapService
 * maps it onto entities after passing validation.
 */
public record RoadmapSpec(
        String title,
        String description,
        String careerGoal,
        String dreamCompany,
        List<MilestoneSpec> milestones) {

    public record MilestoneSpec(
            String title,
            String description,
            RoadmapMilestone.Category category,
            int sequence,
            int estimatedHours,
            RoadmapMilestone.Difficulty difficulty,
            String topicTitle) {
    }
}
