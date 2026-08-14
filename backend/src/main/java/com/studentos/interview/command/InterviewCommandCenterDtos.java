package com.studentos.interview.command;

import com.studentos.interview.dto.InterviewAnalyticsDTO;
import com.studentos.interview.dto.InterviewDTO;
import com.studentos.interview.dto.InterviewResultDTO;
import com.studentos.placement.dto.ApplicationDTO;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class InterviewCommandCenterDtos {
    private InterviewCommandCenterDtos() {}

    public record SetupRecommendation(String targetRole, String difficulty, List<String> enabledTypes,
                                      int recommendedQuestions, Integer timeLimitMinutes, List<String> reasons) {}

    public record ReadinessDimension(String name, Integer score, String state, String source, String explanation) {}

    public record InterviewReadiness(Integer overall, String state, List<ReadinessDimension> dimensions,
                                     List<String> evidenceRules) {}

    public record HistoryItem(Long interviewId, String date, String type, String role, Integer score,
                              String weakestArea, String comparableKey) {}

    public record TrendView(List<InterviewAnalyticsDTO.TrendPoint> points, Integer previous,
                            Integer current, Integer improvement, String explanation) {}

    public record UpcomingInterview(Long applicationId, String company, String role, LocalDateTime scheduledAt,
                                    String stage, String preparationStatus, List<String> preparationTasks,
                                    String dataSource) {}

    public record CodingPractice(Long problemId, String title, String topic, String difficulty, String actionUrl) {}

    public record PlacementProgress(long saved, long applied, long shortlisted, long assessment, long interview,
                                    long selected, long rejected, long withdrawn, String currentStage) {}

    public record RecommendedAction(String title, String reason, String actionUrl, String priority) {}

    public record Dashboard(SetupRecommendation setup, InterviewReadiness readiness,
                            List<UpcomingInterview> upcomingInterviews,
                            List<ApplicationDTO> applications,
                            List<HistoryItem> history,
                            TrendView trend,
                            List<String> weakAreas,
                            List<CodingPractice> codingPractice,
                            List<RecommendedAction> recommendedActions,
                            PlacementProgress placementProgress,
                            InterviewAnalyticsDTO analytics) {}

    public record StartRequest(String interviewType, String targetRole, String difficulty,
                               Integer numberOfQuestions, Integer timeLimitMinutes,
                               Long applicationId, String mode) {}

    public record StartResponse(InterviewDTO interview, Integer timeLimitMinutes, String actionUrl,
                                List<String> integrityNotes) {}

    public record RetryRequest(Long sourceInterviewId, String weakArea, String interviewType) {}

    public record PreparationPlan(String context, List<String> today, List<String> tomorrow,
                                  List<String> beforeInterview, boolean companySpecific) {}

    public record CoachRequest(String question, String mode, Long applicationId) {}

    public record CoachResponse(String answer, boolean aiUsed, List<String> contextUsed) {}

    public record ResultAnalysis(Long interviewId, Integer overallScore, Map<String, Integer> dimensions,
                                 List<String> strongAreas, List<String> weakAreas,
                                 List<String> questionsToReview, List<String> recommendedPractice,
                                 String calculation) {}

    public static ResultAnalysis fromResult(InterviewResultDTO result, String calculation) {
        return new ResultAnalysis(
                result.interviewId(),
                result.overallScore(),
                Map.of(
                        "Technical", result.technicalScore() == null ? -1 : result.technicalScore(),
                        "Communication", result.communicationScore() == null ? -1 : result.communicationScore(),
                        "Behavioral", result.behavioralScore() == null ? -1 : result.behavioralScore(),
                        "Coding", result.codingScore() == null ? -1 : result.codingScore()
                ),
                result.strengths(),
                result.weaknesses(),
                result.questions().stream()
                        .filter(q -> q.overallScore() != null && q.overallScore() < 65)
                        .map(q -> "Q" + q.questionNumber() + ": " + q.question())
                        .toList(),
                result.recommendedTopics(),
                calculation
        );
    }
}
