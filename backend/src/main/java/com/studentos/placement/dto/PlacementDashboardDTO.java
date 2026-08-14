package com.studentos.placement.dto;

/**
 * Placement office dashboard summary (US-PLACE-12/13). All numbers are
 * derived from real application and drive records.
 */
public record PlacementDashboardDTO(
        PlacementAnalyticsDTO analytics,
        long openDrives,
        long totalDrives,
        long totalCompanies) {
}
