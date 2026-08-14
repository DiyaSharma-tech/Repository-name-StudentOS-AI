package com.studentos.placement.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ApplicationDetailDTO(
        Long id,
        String companyName,
        String companyIndustry,
        String role,
        String driveTitle,
        String driveLocation,
        String status,
        LocalDateTime appliedAt,
        LocalDateTime lastUpdatedAt,
        LocalDateTime withdrawnAt,
        String notes,
        List<StatusHistoryEntry> timeline,
        List<InterviewRoundEntry> interviewRounds,
        OfferEntry offer) {

    public record StatusHistoryEntry(
            String oldStatus,
            String newStatus,
            LocalDateTime changedAt,
            String notes) {
    }

    public record InterviewRoundEntry(
            Long id,
            int roundNumber,
            String roundType,
            LocalDateTime scheduledAt,
            String status,
            String result,
            String feedback) {
    }

    public record OfferEntry(
            Long id,
            String role,
            String salary,
            String location,
            LocalDateTime offerDate,
            LocalDateTime joiningDate,
            String status) {
    }
}
