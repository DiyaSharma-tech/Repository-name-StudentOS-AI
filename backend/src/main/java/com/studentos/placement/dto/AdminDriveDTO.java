package com.studentos.placement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Placement office view of a drive (includes company name).
 */
public record AdminDriveDTO(
        Long id,
        Long companyId,
        String companyName,
        String title,
        String role,
        String location,
        String driveType,
        LocalDate startDate,
        LocalDate endDate,
        LocalDate applicationDeadline,
        String status,
        BigDecimal minimumCgpa,
        Integer maximumBacklogs,
        String requiredDegree,
        String requiredBranch,
        List<String> requiredSkills,
        BigDecimal salaryMin,
        BigDecimal salaryMax,
        String description) {
}
