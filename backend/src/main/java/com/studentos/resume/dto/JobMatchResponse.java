package com.studentos.resume.dto;

import java.util.List;

public record JobMatchResponse(
        int matchScore,
        List<String> matchedSkills,
        List<String> missingSkills,
        List<String> matchedKeywords,
        List<String> missingKeywords,
        List<String> recommendations) {
}
