package com.studentos.opportunity.dto;

import java.util.Map;

public record OpportunityAnalyticsDTO(
        long totalOpportunities,
        long publishedOpportunities,
        long closedOpportunities,
        long expiredOpportunities,
        long draftOpportunities,
        long totalApplications,
        Map<String, Long> applicationsByStatus,
        double conversionRate) {
}
