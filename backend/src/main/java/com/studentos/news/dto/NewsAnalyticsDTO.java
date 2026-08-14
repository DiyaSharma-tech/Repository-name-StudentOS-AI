package com.studentos.news.dto;

import java.util.Map;

public record NewsAnalyticsDTO(
        long totalArticles,
        long activeArticles,
        long archivedArticles,
        long totalSources,
        long activeSources,
        long totalReads,
        long totalSaves,
        Map<String, Long> articlesByCategory,
        Map<String, Long> articlesBySource) {
}
