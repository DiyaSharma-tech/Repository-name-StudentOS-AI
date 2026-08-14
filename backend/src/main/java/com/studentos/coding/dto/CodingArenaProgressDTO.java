package com.studentos.coding.dto;

import java.time.LocalDate;
import java.util.List;

public record CodingArenaProgressDTO(
        int solved,
        int attempted,
        long xp,
        int level,
        int streak,
        int longestStreak,
        int totalProblems,
        List<TopicProgressDTO> topics,
        List<ActivityDayDTO> activity) {
}
