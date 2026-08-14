package com.studentos.personalization;

import java.util.List;

public final class PersonalizationDtos {

    private PersonalizationDtos() {
    }

    public record PersonalizationResponse(
            FocusView currentFocus,
            ActionView nextBestAction,
            List<InsightView> weakAreas,
            List<InsightView> strongAreas,
            List<ActionView> recommendedLearning,
            List<ActionView> recommendedCoding,
            List<ActionView> recommendedOpportunities,
            List<ActionView> resumeActions,
            List<ActionView> interviewActions,
            List<ActionView> placementActions,
            MentorContextView mentorContext) {
    }

    public record FocusView(
            String area,
            String title,
            String why,
            String severity,
            String route) {
    }

    public record ActionView(
            String type,
            String title,
            String description,
            String why,
            String priority,
            String route) {
    }

    public record InsightView(
            String area,
            String reason,
            String severity,
            String recommendedAction,
            Integer score) {
    }

    public record MentorContextView(
            String careerGoal,
            String dreamCompany,
            List<String> skills,
            List<String> weakAreas,
            List<String> strongAreas,
            String currentFocus,
            String nextAction,
            Integer resumeScore,
            Integer atsScore,
            Long codingSolved,
            Integer roadmapProgress,
            Integer placementReadiness) {
    }
}
