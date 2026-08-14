package com.studentos.news.dto;

import com.studentos.news.entity.NewsCategory;
import com.studentos.news.entity.NewsArticle;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record AdminNewsRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 300, message = "Title must not exceed 300 characters")
        String title,

        @Size(max = 5000, message = "Description must not exceed 5000 characters")
        String description,

        String content,

        @Size(max = 2000, message = "Summary must not exceed 2000 characters")
        String summary,

        @NotBlank(message = "URL is required")
        @Size(max = 750, message = "URL must not exceed 750 characters")
        String url,

        @Size(max = 750, message = "Image URL must not exceed 750 characters")
        String imageUrl,

        @Size(max = 120, message = "Source name must not exceed 120 characters")
        String sourceName,

        @Size(max = 500, message = "Source URL must not exceed 500 characters")
        String sourceUrl,

        @Size(max = 150, message = "Author must not exceed 150 characters")
        String author,

        NewsCategory category,

        LocalDateTime publishedAt,

        NewsArticle.Status status) {
}
