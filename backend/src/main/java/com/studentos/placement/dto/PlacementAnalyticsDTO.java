package com.studentos.placement.dto;

/**
 * Placement analytics (US-PLACE-12). All rates are derived from real
 * application records; zero applications yields 0 rates, never division
 * by zero or fabricated numbers.
 */
public record PlacementAnalyticsDTO(
        long applications,
        long shortlisted,
        long interviews,
        long offers,
        long rejected,
        int shortlistRate,
        int interviewRate,
        int offerRate) {

    public static PlacementAnalyticsDTO empty() {
        return new PlacementAnalyticsDTO(0, 0, 0, 0, 0, 0, 0, 0);
    }
}
