package com.studentos.recommendation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class RecommendationDtos {

    public record StudentProfileContext(
            Long userId,
            String name,
            String targetRole,
            String careerGoal,
            String dreamCompany,
            Set<String> skills,
            Set<String> interests,
            int resumeCount,
            Integer latestAtsScore,
            int solvedProblemsCount,
            int completedInterviewsCount,
            int activeApplicationsCount,
            int joinedCommunitiesCount,
            int savedOpportunitiesCount,
            int savedNewsCount
    ) {}

    public record RecommendationView(
            Long id,
            String type,
            String targetType,
            Long targetId,
            String title,
            String subtitle,
            int score,
            String reason,
            String priority,
            String status,
            String actionUrl,
            String actionLabel,
            Map<String, Object> metadata
    ) {}

    public record SkillGapView(
            String skillName,
            String currentLevel,
            String targetLevel,
            String priority,
            String reason,
            String suggestedAction
    ) {}

    public record DailyPlanView(
            LocalDate date,
            String summary,
            List<RecommendationView> priorities
    ) {}

    public record WeeklyPlanView(
            LocalDate weekOf,
            String careerFocus,
            int targetApplications,
            int targetPracticeSessions,
            List<RecommendationView> priorities,
            List<SkillGapView> skillFocusAreas
    ) {}

    public record UnifiedRecommendationResponse(
            StudentProfileContext studentContext,
            List<RecommendationView> opportunities,
            List<RecommendationView> skills,
            List<RecommendationView> news,
            List<RecommendationView> communities,
            DailyPlanView dailyPlan,
            List<SkillGapView> skillGaps
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RecommendationFeedbackRequest(
            @NotNull(message = "Feedback type is required")
            String feedback,
            String comment
    ) {}
}
