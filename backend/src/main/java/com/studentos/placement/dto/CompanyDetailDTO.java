package com.studentos.placement.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Company detail view: public info + eligibility criteria + open drives.
 * Internal/administrative data is never exposed.
 */
public record CompanyDetailDTO(
        Long id,
        String name,
        String description,
        String industry,
        String website,
        String location,
        String companySize,
        String logoUrl,
        RequirementInfo requirements,
        List<PlacementDriveDTO> openDrives) {

    public record RequirementInfo(
            BigDecimal minimumCgpa,
            Integer maximumBacklogs,
            String requiredDegree,
            String requiredBranch,
            BigDecimal minimumExperience,
            List<String> requiredSkills,
            List<String> preferredSkills,
            Integer graduationYear) {
    }
}
