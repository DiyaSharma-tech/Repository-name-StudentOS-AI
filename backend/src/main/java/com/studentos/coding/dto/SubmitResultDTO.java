package com.studentos.coding.dto;

import java.util.List;

public record SubmitResultDTO(
        Long submissionId,
        String status,
        int testCasesPassed,
        int testCasesTotal,
        int score,
        int xpEarned,
        int streak,
        boolean solved,
        String message,
        List<AchievementDTO> achievementsUnlocked) {
}
