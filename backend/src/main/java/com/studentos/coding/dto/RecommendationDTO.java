package com.studentos.coding.dto;

public record RecommendationDTO(
        Long problemId,
        String title,
        String difficulty,
        String topic,
        int xpReward,
        String reason) {
}
