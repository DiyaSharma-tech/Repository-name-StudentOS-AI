package com.studentos.ai.dto;

public record AIUsageDTO(
        int usageToday,
        int dailyLimit,
        int remaining,
        boolean enabled) {
}
