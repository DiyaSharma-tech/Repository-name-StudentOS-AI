package com.studentos.opportunity.dto;

import com.studentos.opportunity.entity.OpportunityApplication;

import java.time.LocalDateTime;

public record OpportunityAdminApplicationDTO(
        Long id,
        Long opportunityId,
        String opportunityTitle,
        Long studentId,
        String studentName,
        String studentEmail,
        Long resumeId,
        String coverLetter,
        OpportunityApplication.Status status,
        LocalDateTime appliedAt,
        LocalDateTime lastUpdatedAt,
        LocalDateTime reviewedAt,
        String notes,
        Integer matchScore) {
}
