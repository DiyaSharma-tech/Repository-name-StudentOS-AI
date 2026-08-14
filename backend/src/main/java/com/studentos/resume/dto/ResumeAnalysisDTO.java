package com.studentos.resume.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentos.resume.ResumeAnalysis;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ResumeAnalysisDTO(
        Long id,
        Long resumeId,
        int overallScore,
        int atsScore,
        Map<String, Integer> breakdown,
        List<String> strengths,
        List<String> weaknesses,
        List<String> matchedKeywords,
        List<String> missingKeywords,
        List<String> missingSkills,
        List<String> suggestions,
        String summaryFeedback,
        boolean aiEnabled,
        String analyzedAt) {

    public static ResumeAnalysisDTO from(ResumeAnalysis a) {
        Map<String, Integer> breakdown = new LinkedHashMap<>();
        breakdown.put("keywordMatch", a.getKeywordScore());
        breakdown.put("skillsMatch", a.getSkillsScore());
        breakdown.put("experience", a.getExperienceScore());
        breakdown.put("projects", a.getProjectScore());
        breakdown.put("education", a.getEducationScore());
        breakdown.put("formatting", a.getFormattingScore());
        breakdown.put("contactInformation", a.getContactScore());
        breakdown.put("summary", a.getSummaryScore());
        breakdown.put("content", a.getContentScore());
        return new ResumeAnalysisDTO(
                a.getId(), a.getResumeId(), a.getOverallScore(), a.getAtsScore(), breakdown,
                parseList(a.getStrengths()), parseList(a.getWeaknesses()),
                parseList(a.getMatchedKeywords()), parseList(a.getMissingKeywords()),
                parseList(a.getMissingSkills()), parseList(a.getSuggestions()),
                a.getAnalysisText(), a.isAiEnabled(),
                a.getAnalyzedAt() == null ? null : a.getAnalyzedAt().toString());
    }

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public static List<String> parseList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return OBJECT_MAPPER.readValue(json, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
