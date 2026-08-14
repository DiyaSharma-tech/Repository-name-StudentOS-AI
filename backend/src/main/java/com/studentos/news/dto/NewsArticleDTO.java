package com.studentos.news.dto;

import com.studentos.news.entity.NewsCategory;

import java.time.LocalDateTime;

public record NewsArticleDTO(
        Long id,
        String title,
        String description,
        String summary,
        String url,
        String imageUrl,
        String sourceName,
        String sourceUrl,
        String author,
        NewsCategory category,
        LocalDateTime publishedAt,
        boolean readStatus,
        boolean savedStatus,
        int viewCount,
        int saveCount,
        int shareCount) {
}
