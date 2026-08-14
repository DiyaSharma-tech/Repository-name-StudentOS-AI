package com.studentos.dashboard.dto;

public record CodingProgressDTO(
        long problemsSolved,
        long problemsAttempted,
        long xp,
        int level,
        int currentStreak) {

    public static CodingProgressDTO empty() {
        return new CodingProgressDTO(0, 0, 0, 1, 0);
    }
}
