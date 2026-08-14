package com.studentos.community.dto;

import java.util.List;

public record CommunityRecommendationDTO(
        CommunityDTO community,
        int relevanceScore,
        String reason,
        List<String> matchingSkills
) {}
