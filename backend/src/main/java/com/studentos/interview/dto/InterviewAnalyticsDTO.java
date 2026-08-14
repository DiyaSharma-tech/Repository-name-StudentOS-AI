package com.studentos.interview.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record InterviewAnalyticsDTO(
        long interviewCount,
        long completedInterviews,
        Integer averageScore,
        Integer latestScore,
        Integer highestScore,
        Integer lowestScore,
        Integer averageReadiness,
        long strongCount,
        long goodCount,
        long needsImprovementCount,
        Integer technicalAverage,
        Integer communicationAverage,
        Integer behavioralAverage,
        Integer codingAverage,
        Map<String, Integer> byType,
        Map<String, Integer> byTopic,
        List<TrendPoint> trend,
        String weakestTopic,
        String summaryNote) {

    public record TrendPoint(String date, int score) {
    }

    public static InterviewAnalyticsDTO empty() {
        return new InterviewAnalyticsDTO(0, 0, null, null, null, null, null,
                0, 0, 0, null, null, null, null,
                Map.of(), Map.of(), new ArrayList<>(), null,
                "No interviews yet. Complete a mock interview to see your analytics.");
    }
}
