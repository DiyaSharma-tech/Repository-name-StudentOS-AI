package com.studentos.opportunity.dto;

import java.util.List;

/**
 * Deterministic match breakdown (US-OPP-08/09/10). No AI component:
 * eligibility + skill + resume + career + experience scores are computed
 * from persisted student/opportunity data with configured weights.
 */
public record OpportunityMatchDTO(
        int overallMatch,
        String eligibilityStatus,
        int eligibilityScore,
        int skillMatch,
        int resumeMatch,
        int careerRelevance,
        int experienceMatch,
        List<String> matchingSkills,
        List<String> missingSkills,
        List<String> matchingPreferred,
        List<String> resumeMissingKeywords,
        List<String> relevantProjects,
        int totalRequiredSkills,
        String matchLevel,
        String formula,
        List<String> explanation) {
}
