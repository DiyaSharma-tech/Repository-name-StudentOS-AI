package com.studentos.placement.dto;

import java.util.List;

/**
 * Deterministic eligibility result. Status is ELIGIBLE / NOT_ELIGIBLE /
 * UNKNOWN. UNKNOWN means at least one required condition could not be
 * verified because the student profile does not carry the needed data -
 * it is never treated as ELIGIBLE. AI never participates in this decision.
 */
public record EligibilityDTO(
        boolean eligible,
        String status,
        List<RequirementCheck> requirements) {

    public record RequirementCheck(
            String name,
            String required,
            String student,
            boolean passed,
            boolean verified) {
    }
}
