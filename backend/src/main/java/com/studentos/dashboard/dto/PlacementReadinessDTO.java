package com.studentos.dashboard.dto;

public record PlacementReadinessDTO(
        boolean available,
        int overall,
        int dsa,
        int coreCs,
        int resumeScore,
        int interview,
        int communication) {

    public static PlacementReadinessDTO empty() {
        return new PlacementReadinessDTO(false, 0, 0, 0, 0, 0, 0);
    }
}
