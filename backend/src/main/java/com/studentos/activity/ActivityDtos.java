package com.studentos.activity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class ActivityDtos {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ClientActivityRequest(
            @NotNull(message = "Event type is required")
            ActivityEventType eventType,
            ActivityEntityType entityType,
            Long entityId,
            String title,
            Map<String, Object> metadata
    ) {}

    public record ActivityEventView(
            Long id,
            Long userId,
            ActivityEventType eventType,
            ActivityEntityType entityType,
            Long entityId,
            String title,
            String metadata,
            LocalDateTime createdAt
    ) {}

    public record FunnelStage(
            String stageName,
            long count,
            double conversionRate
    ) {}

    public record ActivityAnalyticsView(
            long dailyActiveUsers,
            long weeklyActiveUsers,
            long monthlyActiveUsers,
            long totalEvents,
            long opportunityViews,
            long applications,
            long communityInteractions,
            long newsViews,
            long aiInteractions,
            long recommendationClicks,
            List<FunnelStage> opportunityFunnel,
            List<FunnelStage> recommendationFunnel,
            List<FunnelStage> newsFunnel,
            List<FunnelStage> communityFunnel
    ) {}
}
