package com.studentos.news.dto;

import com.studentos.news.entity.NewsCategory;

import java.time.LocalDateTime;
import java.util.List;

public record NewsDetailDTO(
        Long id,
        String title,
        String description,
        String content,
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
        int shareCount,
        int relevanceScore,
        String careerReason,
        List<String> relatedSkills,
        List<RelatedOpportunityDTO> relatedOpportunities) {

    public record RelatedOpportunityDTO(
            Long id,
            String title,
            String role,
            String companyName,
            String location,
            String type,
            Integer matchScore) {}
}
