package com.studentos.career;

import java.util.List;

public final class CareerDtos {
    private CareerDtos() {}

    public enum ReadinessState { NOT_READY, BUILDING, NEAR_READY, READY }
    public enum SkillConfidence { HIGH, MEDIUM, LOW, UNKNOWN }

    public record CareerProfileView(
            String careerGoal,
            String targetRole,
            String dreamCompany,
            String branch,
            Integer semester,
            List<String> skills) {}

    public record ReadinessDimension(String name, Integer score, String source, String reason) {}

    public record CareerReadinessView(
            Integer overall,
            ReadinessState state,
            String weakestArea,
            List<ReadinessDimension> dimensions) {}

    public record SkillEvidenceView(
            String skill,
            SkillConfidence confidence,
            List<String> sources,
            Integer score) {}

    public record SkillGapView(
            String targetRole,
            List<String> strongSkills,
            List<String> developingSkills,
            List<String> missingSkills,
            List<String> insufficientEvidence,
            List<SkillEvidenceView> evidence) {}

    public record ResumeCareerView(
            boolean available,
            Integer score,
            Integer atsScore,
            Integer alignment,
            List<String> missingSkills,
            List<String> recommendations) {}

    public record CodingCareerView(
            long solved,
            long attempted,
            Integer successRate,
            List<String> weakTopics,
            List<String> strongTopics,
            String recommendation) {}

    public record InterviewCareerView(
            boolean available,
            Integer averageScore,
            Integer latestScore,
            String weakestCategory,
            String recommendation) {}

    public record OpportunityCareerView(
            Long id,
            String title,
            Integer matchScore,
            String eligibility,
            List<String> matchingSkills,
            List<String> missingSkills,
            String recommendation,
            String actionUrl) {}

    public record ProjectCareerView(
            long total,
            long completed,
            long featured,
            Integer completeness,
            List<String> technologies,
            String recommendation) {}

    public record ApplicationPipelineView(
            long discovered,
            long saved,
            long applied,
            long shortlisted,
            long interview,
            long selected,
            long rejected,
            Integer conversionRate,
            String nextAction) {}

    public record NextActionView(
            String title,
            String reason,
            String type,
            String route,
            String priority) {}

    public record CareerResponse(
            CareerProfileView profile,
            CareerReadinessView readiness,
            SkillGapView skillGap,
            ResumeCareerView resume,
            CodingCareerView coding,
            InterviewCareerView interview,
            ProjectCareerView projects,
            List<OpportunityCareerView> topOpportunities,
            ApplicationPipelineView applicationPipeline,
            NextActionView nextBestAction) {}

    public record AskRequest(String question) {}

    public record AskResponse(String answer, boolean aiUsed, List<NextActionView> actions) {}
}
