package com.studentos.opportunity.dto;

import com.studentos.opportunity.entity.Opportunity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Card view of an opportunity (US-OPP-02/51). Personalized fields (match,
 * eligibility, saved/applied state) are null/absent when not computed.
 */
public record OpportunityDTO(
        Long id,
        String title,
        Opportunity.Type type,
        Long companyId,
        String companyName,
        String role,
        String location,
        boolean remote,
        Opportunity.EmploymentType employmentType,
        Opportunity.ExperienceLevel experienceLevel,
        BigDecimal salaryMin,
        BigDecimal salaryMax,
        String currency,
        String source,
        LocalDateTime publishedAt,
        LocalDateTime applicationDeadline,
        String status,
        List<String> requiredSkills,
        List<String> preferredSkills,
        Long daysRemaining,
        boolean deadlinePassed,
        boolean saved,
        boolean applied,
        String applicationStatus,
        String eligibilityStatus,
        Integer matchScore) {

    public static OpportunityDTO card(Opportunity o, String companyName, String status,
                                      List<String> required, List<String> preferred,
                                      Long daysRemaining, boolean saved, boolean applied,
                                      String applicationStatus, String eligibilityStatus,
                                      Integer matchScore) {
        return new OpportunityDTO(o.getId(), o.getTitle(), o.getType(), o.getCompanyId(),
                companyName, o.getRole(), o.getLocation(), o.isRemote(), o.getEmploymentType(),
                o.getExperienceLevel(), o.getSalaryMin(), o.getSalaryMax(), o.getCurrency(),
                o.getSource().name(), o.getPublishedAt(), o.getApplicationDeadline(), status,
                required, preferred, daysRemaining,
                o.getApplicationDeadline() != null && o.getApplicationDeadline().isBefore(
                        java.time.LocalDateTime.now()),
                saved, applied, applicationStatus, eligibilityStatus, matchScore);
    }
}
