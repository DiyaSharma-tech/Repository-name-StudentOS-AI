package com.studentos.news.dto;

public record TrendingNewsDTO(
        NewsArticleDTO article,
        double trendingScore) {
}
