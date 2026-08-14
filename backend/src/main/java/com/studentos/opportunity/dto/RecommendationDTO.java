package com.studentos.opportunity.dto;

/**
 * A recommended opportunity with its deterministic explanation (US-OPP-15/42).
 */
public record RecommendationDTO(
        OpportunityDTO opportunity,
        java.util.List<String> reasons,
        int rank) {
}
