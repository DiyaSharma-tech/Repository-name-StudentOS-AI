package com.studentos.opportunity.dto;

import java.math.BigDecimal;

/**
 * Server-side filter set for the opportunity listing (US-OPP-03/04).
 * All values come from validated query parameters; null means "no filter".
 */
public record OpportunityFilterDTO(
        String search,
        String keyword,
        String type,
        String role,
        String location,
        Boolean remote,
        String company,
        String experienceLevel,
        String skills,
        BigDecimal salaryMin,
        BigDecimal salaryMax,
        String deadlineBefore,
        String deadlineAfter,
        Boolean eligible,
        Boolean saved,
        String sort,
        int page,
        int size) {
}
