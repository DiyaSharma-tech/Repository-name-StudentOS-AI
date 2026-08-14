package com.studentos.placement.dto;

import java.time.LocalDateTime;

public record ApplicationDTO(
        Long id,
        Long driveId,
        String companyName,
        String companyIndustry,
        String role,
        String driveTitle,
        String status,
        LocalDateTime appliedAt,
        LocalDateTime lastUpdatedAt,
        String nextStep) {
}
