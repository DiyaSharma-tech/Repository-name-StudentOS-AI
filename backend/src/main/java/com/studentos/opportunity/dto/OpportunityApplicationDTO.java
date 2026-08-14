package com.studentos.opportunity.dto;

import com.studentos.opportunity.entity.OpportunityApplication;

import java.time.LocalDateTime;

/**
 * Application tracking record view (US-OPP-12/17).
 */
public record OpportunityApplicationDTO(
        Long id,
        Long opportunityId,
        String opportunityTitle,
        String companyName,
        OpportunityApplication.Status status,
        LocalDateTime appliedAt,
        LocalDateTime lastUpdatedAt,
        String notes,
        Integer matchScore,
        LocalDateTime deadline,
        Long daysRemaining,
        String nextStep,
        java.util.List<HistoryEntry> history,
        Long resumeId,
        String coverLetter,
        LocalDateTime reviewedAt,
        LocalDateTime withdrawnAt) {

    public OpportunityApplicationDTO(
            Long id,
            Long opportunityId,
            String opportunityTitle,
            String companyName,
            OpportunityApplication.Status status,
            LocalDateTime appliedAt,
            LocalDateTime lastUpdatedAt,
            String notes,
            Integer matchScore,
            LocalDateTime deadline,
            Long daysRemaining,
            String nextStep,
            java.util.List<HistoryEntry> history) {
        this(id, opportunityId, opportunityTitle, companyName, status, appliedAt, lastUpdatedAt, notes,
                matchScore, deadline, daysRemaining, nextStep, history, null, null, null, null);
    }

    public record HistoryEntry(String fromStatus, String toStatus, LocalDateTime changedAt, String notes) {
    }
}
