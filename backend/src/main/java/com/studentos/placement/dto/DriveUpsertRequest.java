package com.studentos.placement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Create/update payload for a placement drive (admin/placement workflow).
 */
public record DriveUpsertRequest(
        @NotNull(message = "companyId is required")
        Long companyId,

        @NotBlank(message = "title is required")
        @Size(max = 200, message = "title must be at most 200 characters")
        String title,

        @NotBlank(message = "role is required")
        @Size(max = 200, message = "role must be at most 200 characters")
        String role,

        @Size(max = 5000, message = "description must be at most 5000 characters")
        String description,

        @Size(max = 200, message = "location must be at most 200 characters")
        String location,

        String driveType,

        LocalDate startDate,

        LocalDate endDate,

        LocalDate applicationDeadline,

        BigDecimal minimumCgpa,

        Integer maximumBacklogs,

        @Size(max = 100, message = "requiredDegree must be at most 100 characters")
        String requiredDegree,

        @Size(max = 100, message = "requiredBranch must be at most 100 characters")
        String requiredBranch,

        List<String> requiredSkills,

        BigDecimal salaryMin,

        BigDecimal salaryMax) {
}
