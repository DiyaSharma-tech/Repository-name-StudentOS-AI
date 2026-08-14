package com.studentos.opportunity.dto;

import com.studentos.opportunity.entity.Opportunity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Full detail view (US-OPP-06): card facts + description + validated
 * external URL + eligibility checks + full match breakdown.
 */
public record OpportunityDetailDTO(
        OpportunityDTO card,
        String description,
        String applicationUrl,
        OpportunityEligibilityDTO eligibility,
        OpportunityMatchDTO match) {
}
