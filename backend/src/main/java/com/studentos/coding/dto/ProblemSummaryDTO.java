package com.studentos.coding.dto;

public record ProblemSummaryDTO(
        Long id,
        String slug,
        String title,
        String difficulty,
        String topic,
        int xpReward,
        boolean solved) {
}
