package com.studentos.opportunity.dto;

import java.util.List;

/**
 * Deterministic per-opportunity eligibility (US-OPP-07). Produced by
 * OpportunityEligibilityService which delegates to the Part 10
 * EligibilityService algorithm - AI never decides eligibility.
 */
public record OpportunityEligibilityDTO(
        boolean eligible,
        String status,
        List<RequirementCheck> checks) {

    public record RequirementCheck(String requirement, String required, String student,
                                   boolean passed, boolean verified) {
    }
}
