package com.studentos.coding.dto;

import java.util.List;

public record ProblemDetailDTO(
        Long id,
        String slug,
        String title,
        String description,
        String difficulty,
        String topic,
        int xpReward,
        int timeLimitMs,
        int memoryLimitKb,
        String sampleInput,
        String sampleOutput,
        boolean solved,
        int attempts,
        List<LanguageDTO> languages) {
}
