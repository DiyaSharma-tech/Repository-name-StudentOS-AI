package com.studentos.news.dto;

import java.util.List;

public record RecommendedNewsDTO(
        NewsArticleDTO article,
        int relevanceScore,
        String reason,
        List<String> matchingSkills) {
}
