package com.studentos.dashboard.dto;

import java.time.LocalDateTime;

public record AchievementSummaryDTO(
        String title,
        String description,
        String icon,
        LocalDateTime unlockedAt) {
}
