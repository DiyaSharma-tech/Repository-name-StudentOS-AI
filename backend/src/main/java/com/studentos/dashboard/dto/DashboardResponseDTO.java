package com.studentos.dashboard.dto;

import java.util.List;

public record DashboardResponseDTO(
        StudentSummaryDTO student,
        ResumeSummaryDTO resume,
        LearningProgressDTO learning,
        CodingProgressDTO coding,
        RoadmapProgressDTO roadmap,
        PlacementReadinessDTO placement,
        List<AchievementSummaryDTO> achievements,
        List<ActivityDTO> recentActivity,
        List<RecommendationDTO> recommendations,
        List<com.studentos.opportunity.dto.RecommendationDTO> topOpportunities) {
}
