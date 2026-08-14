package com.studentos.placement.dto;

import com.studentos.placement.dto.CompanyMatchDTO;

/**
 * A target (watchlisted) company with its current match score.
 */
public record CompanyTargetDTO(
        Long id,
        Long companyId,
        String companyName,
        String industry,
        int priority,
        CompanyMatchDTO match) {
}
