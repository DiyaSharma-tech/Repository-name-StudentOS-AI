package com.studentos.news.dto;

import java.util.List;

public record AINewsSummaryDTO(
        Long articleId,
        String keyPoint,
        String whyItMatters,
        String careerImpact,
        List<String> importantTechnologies,
        String potentialImpact,
        String mode) {
}
