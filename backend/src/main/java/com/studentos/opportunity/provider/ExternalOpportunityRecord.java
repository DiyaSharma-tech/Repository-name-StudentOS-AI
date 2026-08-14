package com.studentos.opportunity.provider;

import com.studentos.opportunity.entity.Opportunity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Raw external opportunity as reported by a provider, before validation,
 * normalization and deduplication (US-OPP-18).
 */
public record ExternalOpportunityRecord(
        String title,
        String description,
        String type,
        String companyName,
        String role,
        String location,
        Boolean remote,
        String employmentType,
        String experienceLevel,
        BigDecimal salaryMin,
        BigDecimal salaryMax,
        String currency,
        String applicationUrl,
        Opportunity.Source source,
        String sourceOpportunityId,
        LocalDateTime publishedAt,
        LocalDateTime applicationDeadline,
        String status,
        Requirements requirements) {

    public record Requirements(
            BigDecimal minimumCgpa,
            Integer maximumBacklogs,
            String requiredDegree,
            String requiredBranch,
            Integer graduationYear,
            BigDecimal minimumExperience,
            List<String> requiredSkills,
            List<String> preferredSkills) {
    }
}
