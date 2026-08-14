package com.studentos.roadmap.dto;

public record MilestoneCompletionResultDTO(
        Long milestoneId,
        String title,
        boolean completed,
        boolean alreadyCompleted,
        int xpEarned,
        Long nextMilestoneId,
        boolean unlockedNextMilestone) {
}
