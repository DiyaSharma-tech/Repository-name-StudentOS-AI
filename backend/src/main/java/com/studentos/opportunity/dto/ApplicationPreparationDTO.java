package com.studentos.opportunity.dto;

import java.util.List;

public record ApplicationPreparationDTO(
        Long applicationId,
        Long opportunityId,
        String opportunityTitle,
        String companyName,
        String targetRole,
        String advisorDecision,
        String advisorExplanation,
        int matchScore,
        String matchLevel,
        String eligibilityStatus,
        List<ChecklistItem> checklist,
        List<String> skillGaps,
        List<String> projectEvidence,
        List<String> resumeGaps,
        List<ActionLink> actions) {

    public record ChecklistItem(String key, String label, String status, String detail) {}

    public record ActionLink(String label, String href, String type) {}
}
