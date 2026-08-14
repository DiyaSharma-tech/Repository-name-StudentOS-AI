package com.studentos.interview.service;

import com.studentos.interview.dto.InterviewAnalyticsDTO;
import com.studentos.interview.entity.InterviewScore;
import com.studentos.interview.repository.InterviewScoreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregates the student's interview history into the analytics used by the
 * dashboard and the AI Mentor. Everything is computed from stored scores;
 * no AI call is made here.
 */
@Service
public class InterviewAnalyticsService {

    private static final int NORM_DAYS = 30;

    private final InterviewScoreRepository scoreRepository;

    public InterviewAnalyticsService(InterviewScoreRepository scoreRepository) {
        this.scoreRepository = scoreRepository;
    }

    @Transactional(readOnly = true)
    public InterviewAnalyticsDTO getAnalytics(Long userId) {
        List<InterviewScore> scores = scoreRepository
                .findByUserIdOrderByCompletedAtDesc(userId);
        if (scores.isEmpty()) {
            return InterviewAnalyticsDTO.empty();
        }

        int totalInterviews = scores.size();
        double avg = scores.stream().mapToInt(InterviewScore::getOverallScore).average().orElse(0);
        int averageScore = (int) Math.round(avg);
        InterviewScore latest = scores.get(0);
        int latestScore = latest.getOverallScore();
        int best = scores.stream().mapToInt(InterviewScore::getOverallScore).max().orElse(0);
        int worst = scores.stream().mapToInt(InterviewScore::getOverallScore).min().orElse(0);

        int completed = 0;
        int strong = 0;
        int good = 0;
        int needsImprovement = 0;
        double technicalSum = 0;
        double communicationSum = 0;
        double behavioralSum = 0;
        double codingSum = 0;
        int technicalN = 0;
        int communicationN = 0;
        int behavioralN = 0;
        int codingN = 0;
        Map<String, Integer> byType = new LinkedHashMap<>();
        Map<String, Integer> byTopic = new LinkedHashMap<>();

        for (InterviewScore s : scores) {
            completed++;
            if (s.getOverallScore() >= 85) strong++;
            else if (s.getOverallScore() >= 70) good++;
            else needsImprovement++;
            if (s.getTechnicalScore() != null) { technicalSum += s.getTechnicalScore(); technicalN++; }
            if (s.getCommunicationScore() != null) { communicationSum += s.getCommunicationScore(); communicationN++; }
            if (s.getBehavioralScore() != null) { behavioralSum += s.getBehavioralScore(); behavioralN++; }
            if (s.getCodingScore() != null) { codingSum += s.getCodingScore(); codingN++; }
            byType.merge(s.getInterviewType().name(), 1, Integer::sum);
            if (s.getTopic() != null && !s.getTopic().isBlank()) {
                byTopic.merge(s.getTopic(), 1, Integer::sum);
            }
        }

        LocalDateTime cutoff = LocalDateTime.now().minusDays(NORM_DAYS);
        long recent = scores.stream().filter(s -> s.getCompletedAt().isAfter(cutoff)).count();
        int normalized = recent == 0 ? 0 : (int) Math.round(recent * 30.0 / NORM_DAYS);

        List<InterviewAnalyticsDTO.TrendPoint> trend = buildTrend(scores);

        String worstTopic = byTopic.entrySet().stream()
                .min(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);

        String note = describeNote(averageScore, recent, latestScore);

        return new InterviewAnalyticsDTO(
                totalInterviews, completed, averageScore, latestScore, best, worst,
                avg(normalized), strong, good, needsImprovement,
                pct(technicalSum, technicalN), pct(communicationSum, communicationN),
                pct(behavioralSum, behavioralN), pct(codingSum, codingN),
                byType, byTopic, trend, worstTopic, note);
    }

    /**
     * Textual summary used by the AI Mentor widget and the interview page.
     * Pure rule-based; deterministic and free of extra AI calls.
     */
    @Transactional(readOnly = true)
    public String describeRecentPerformance(Long userId) {
        List<InterviewScore> scores = scoreRepository
                .findByUserIdOrderByCompletedAtDesc(userId);
        if (scores.isEmpty()) {
            return "No interview attempts yet. Complete your first mock interview to get a personal performance summary.";
        }
        InterviewScore latest = scores.get(0);
        int overall = latest.getOverallScore();
        String trend;
        if (scores.size() >= 2) {
            int prev = scores.get(1).getOverallScore();
            if (overall > prev) trend = "improving (up " + (overall - prev) + " pts vs your last attempt)";
            else if (overall < prev) trend = "declining (down " + (prev - overall) + " pts vs your last attempt)";
            else trend = "stable (same score as your last attempt)";
        } else {
            trend = "first recorded attempt";
        }
        String level = overall >= 85 ? "strong" : overall >= 70 ? "good" : "still developing";
        return String.format(
                "Your latest %s interview scored %d/100 - %s, and your performance is %s. "
                        + "Over %d attempt(s) your average is %d/100.",
                latest.getInterviewType().name().toLowerCase(), overall, level, trend,
                scores.size(), (int) Math.round(scores.stream().mapToInt(InterviewScore::getOverallScore).average().orElse(0)));
    }

    private List<InterviewAnalyticsDTO.TrendPoint> buildTrend(List<InterviewScore> scores) {
        Map<LocalDate, List<Integer>> byDay = new LinkedHashMap<>();
        for (InterviewScore s : scores) {
            byDay.computeIfAbsent(s.getCompletedAt().toLocalDate(), k -> new ArrayList<>())
                    .add(s.getOverallScore());
        }
        List<InterviewAnalyticsDTO.TrendPoint> points = new ArrayList<>();
        for (Map.Entry<LocalDate, List<Integer>> e : byDay.entrySet()) {
            int avg = (int) Math.round(e.getValue().stream().mapToInt(Integer::intValue).average().orElse(0));
            points.add(new InterviewAnalyticsDTO.TrendPoint(e.getKey().toString(), avg));
        }
        points.sort(Comparator.comparing(InterviewAnalyticsDTO.TrendPoint::date));
        return points;
    }

    private String describeNote(int average, long recentCount, int latest) {
        if (average >= 85) {
            return "Excellent performance. Keep it up and focus on advanced topics.";
        }
        if (average >= 70) {
            return "Good foundation. Consistent practice on weak topics will push you into the strong band.";
        }
        if (recentCount >= 3) {
            return "Recent attempts are frequent but scores are below target. Revisit fundamentals before the next attempt.";
        }
        return "The more consistently you practice, the faster your scores will climb.";
    }

    private Integer pct(double sum, int n) {
        return n == 0 ? null : (int) Math.round(sum / n);
    }

    private int avg(int normalized) {
        return Math.max(0, Math.min(30, normalized));
    }
}
