package com.studentos.community.dto;

public record TrendingPostDTO(
        PostDTO post,
        double trendingScore
) {}
