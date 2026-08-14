package com.studentos.dashboard.dto;

import java.util.List;

public record ResumeSummaryDTO(
        boolean available,
        Integer score,
        Integer atsScore,
        String status,
        List<String> missingSkills) {

    public static ResumeSummaryDTO empty() {
        return new ResumeSummaryDTO(false, null, null, null, List.of());
    }
}
