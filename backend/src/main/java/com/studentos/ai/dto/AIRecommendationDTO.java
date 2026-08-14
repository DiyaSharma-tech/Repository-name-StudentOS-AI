package com.studentos.ai.dto;

public record AIRecommendationDTO(
        String type,
        String title,
        String description,
        String actionLink,
        int priority) {
}
