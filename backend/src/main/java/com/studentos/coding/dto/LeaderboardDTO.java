package com.studentos.coding.dto;

import java.util.List;

public record LeaderboardDTO(
        List<LeaderboardEntryDTO> entries,
        Integer myRank) {

    public record LeaderboardEntryDTO(
            int rank,
            String displayName,
            long xp,
            int level) {
    }
}
