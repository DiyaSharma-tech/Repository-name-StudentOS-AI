package com.studentos.news.dto;

import com.studentos.news.entity.NewsSource;

import java.time.LocalDateTime;

public record NewsSourceDTO(
        Long id,
        String name,
        String baseUrl,
        NewsSource.SourceType sourceType,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
