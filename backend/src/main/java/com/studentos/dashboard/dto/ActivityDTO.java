package com.studentos.dashboard.dto;

import java.time.LocalDateTime;

public record ActivityDTO(
        String activityType,
        String description,
        Long referenceId,
        LocalDateTime createdAt) {
}
