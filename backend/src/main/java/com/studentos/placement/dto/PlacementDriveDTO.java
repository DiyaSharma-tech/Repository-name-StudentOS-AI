package com.studentos.placement.dto;

import com.studentos.placement.entity.PlacementDrive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PlacementDriveDTO(
        Long id,
        String title,
        String role,
        String description,
        String location,
        String driveType,
        LocalDate startDate,
        LocalDate endDate,
        LocalDate applicationDeadline,
        String status,
        String companyName,
        Long companyId,
        String industry,
        BigDecimal salaryMin,
        BigDecimal salaryMax,
        List<String> requiredSkills,
        String eligibilityStatus,
        boolean applied,
        long daysRemainingToDeadline) {

    public static PlacementDriveDTO from(PlacementDrive d, String companyName, String industry,
                                         String eligibilityStatus, boolean applied) {
        long daysRemaining = d.getApplicationDeadline() == null ? -1
                : java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), d.getApplicationDeadline());
        return new PlacementDriveDTO(
                d.getId(), d.getTitle(), d.getRole(), d.getDescription(), d.getLocation(), d.getDriveType(),
                d.getStartDate(), d.getEndDate(), d.getApplicationDeadline(), d.getStatus().name(),
                companyName, d.getCompanyId(), industry, d.getSalaryMin(), d.getSalaryMax(),
                d.getRequiredSkills(), eligibilityStatus, applied, daysRemaining);
    }
}
