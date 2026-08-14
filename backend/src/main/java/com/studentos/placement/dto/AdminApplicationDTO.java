package com.studentos.placement.dto;

import java.time.LocalDateTime;

/**
 * Candidate row for the placement office pipeline view.
 */
public record AdminApplicationDTO(
        Long id,
        Long driveId,
        String driveTitle,
        String role,
        String studentName,
        String studentEmail,
        String status,
        LocalDateTime appliedAt,
        LocalDateTime lastUpdatedAt) {
}
