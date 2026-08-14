package com.studentos.placement.dto;

import java.util.List;

/**
 * Company match score (US-PLACE-14). A recommendation metric, never a
 * hiring prediction or an authoritative eligibility decision - the
 * eligibility field comes from EligibilityService (ELIGIBLE/NOT_ELIGIBLE/
 * UNKNOWN), not from the match heuristic.
 */
public record CompanyMatchDTO(
        int matchScore,
        String eligibility,
        int skillMatch,
        int resumeMatch,
        int codingReadiness,
        int interviewReadiness,
        List<String> missingSkills) {
}
