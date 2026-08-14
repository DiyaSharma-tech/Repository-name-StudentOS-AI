package com.studentos.profile.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

/**
 * Academic data required by the placement eligibility engine. Missing
 * values are allowed (eligibility then reports UNKNOWN, never a pass).
 */
public record ProfileAcademicUpdateRequest(
        @DecimalMin(value = "0.0", message = "cgpa must be at least 0.0")
        @DecimalMax(value = "10.0", message = "cgpa must be at most 10.0")
        BigDecimal cgpa,

        @Min(value = 0, message = "backlogs must be at least 0")
        Integer backlogs,

        @Min(value = 1990, message = "graduationYear is not valid")
        @Max(value = 2100, message = "graduationYear is not valid")
        Integer graduationYear,

        @DecimalMin(value = "0.0", message = "yearsOfExperience must be at least 0")
        BigDecimal yearsOfExperience) {
}
