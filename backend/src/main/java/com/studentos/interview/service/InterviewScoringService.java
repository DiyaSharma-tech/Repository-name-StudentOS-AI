package com.studentos.interview.service;

import com.studentos.interview.entity.InterviewFeedback;
import com.studentos.interview.entity.InterviewQuestion;
import com.studentos.interview.entity.MockInterview;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Deterministic final scoring. The interview's overall score is the average
 * of the per-answer evaluations (the AI never picks the final score), and
 * mixed interviews aggregate the four dimensions with configurable weights.
 * Readiness is derived from the score and the improvement trend.
 */
@Service
public class InterviewScoringService {

    private final double technicalWeight;
    private final double communicationWeight;
    private final double behavioralWeight;
    private final double codingWeight;

    private final int strongThreshold;
    private final int goodThreshold;
    private final int needsImprovementThreshold;

    public InterviewScoringService(
            @Value("${studentos.interview.weights.technical:40}") double technicalWeight,
            @Value("${studentos.interview.weights.communication:20}") double communicationWeight,
            @Value("${studentos.interview.weights.behavioral:20}") double behavioralWeight,
            @Value("${studentos.interview.weights.coding:20}") double codingWeight,
            @Value("${studentos.interview.readiness.strong:85}") int strongThreshold,
            @Value("${studentos.interview.readiness.good:70}") int goodThreshold,
            @Value("${studentos.interview.readiness.needs-improvement:50}") int needsImprovementThreshold) {
        this.technicalWeight = technicalWeight;
        this.communicationWeight = communicationWeight;
        this.behavioralWeight = behavioralWeight;
        this.codingWeight = codingWeight;
        this.strongThreshold = strongThreshold;
        this.goodThreshold = goodThreshold;
        this.needsImprovementThreshold = needsImprovementThreshold;
    }

    /**
     * @return [technical, communication, behavioral, coding, overall] where
     *         missing dimensions for non-mixed interviews stay null.
     */
    public int[] computeDimensions(List<InterviewQuestion> questions,
                                   Map<Long, InterviewFeedback> feedbackByQuestionId,
                                   MockInterview.InterviewType type) {
        double technicalSum = 0;
        double communicationSum = 0;
        double behavioralSum = 0;
        double codingSum = 0;
        int technicalN = 0;
        int communicationN = 0;
        int behavioralN = 0;
        int codingN = 0;

        for (InterviewQuestion q : questions) {
            InterviewFeedback f = feedbackByQuestionId.get(q.getId());
            if (f == null) {
                continue;
            }
            if (f.getCommunicationScore() != null) {
                communicationSum += f.getCommunicationScore();
                communicationN++;
            }
            switch (q.getQuestionType()) {
                case TECHNICAL, SYSTEM_DESIGN, PROJECT -> {
                    if (f.getTechnicalScore() != null) {
                        technicalSum += f.getTechnicalScore();
                        technicalN++;
                    }
                }
                case CODING -> {
                    if (f.getTechnicalScore() != null) {
                        codingSum += f.getTechnicalScore();
                        codingN++;
                    }
                }
                case HR, BEHAVIORAL -> {
                    behavioralSum += f.getOverallScore();
                    behavioralN++;
                }
                default -> {
                }
            }
        }

        Integer technical = average(technicalSum, technicalN);
        Integer communication = average(communicationSum, communicationN);
        Integer behavioral = average(behavioralSum, behavioralN);
        Integer coding = average(codingSum, codingN);

        int overall;
        if (type == MockInterview.InterviewType.MIXED) {
            double totalWeight = 0;
            double weighted = 0;
            if (technical != null) { weighted += technical * technicalWeight; totalWeight += technicalWeight; }
            if (communication != null) { weighted += communication * communicationWeight; totalWeight += communicationWeight; }
            if (behavioral != null) { weighted += behavioral * behavioralWeight; totalWeight += behavioralWeight; }
            if (coding != null) { weighted += coding * codingWeight; totalWeight += codingWeight; }
            overall = totalWeight == 0 ? 0 : (int) Math.round(weighted / totalWeight);
        } else {
            List<Double> scores = feedbackByQuestionId.values().stream()
                    .map(InterviewFeedback::getOverallScore)
                    .map(Integer::doubleValue)
                    .toList();
            overall = scores.isEmpty() ? 0 : (int) Math.round(scores.stream().mapToDouble(Double::doubleValue).average().orElse(0));
        }
        return new int[]{
                technical == null ? -1 : technical,
                communication == null ? -1 : communication,
                behavioral == null ? -1 : behavioral,
                coding == null ? -1 : coding,
                Math.max(0, Math.min(100, overall))
        };
    }

    /**
     * Readiness = overall score, adjusted by the trend (+3 when improving
     * over the previous interview, -3 when declining), clamped to 0-100.
     */
    public int computeReadiness(int overallScore, Integer previousScore) {
        int readiness = overallScore;
        if (previousScore != null) {
            if (overallScore > previousScore) {
                readiness += 3;
            } else if (overallScore < previousScore) {
                readiness -= 3;
            }
        }
        return Math.max(0, Math.min(100, readiness));
    }

    public String readinessLabel(int readiness) {
        if (readiness >= strongThreshold) {
            return "STRONG";
        }
        if (readiness >= goodThreshold) {
            return "GOOD";
        }
        if (readiness >= needsImprovementThreshold) {
            return "NEEDS_IMPROVEMENT";
        }
        return "NEEDS_SIGNIFICANT_PREPARATION";
    }

    public Map<String, Double> weights() {
        return Map.of(
                "technical", technicalWeight,
                "communication", communicationWeight,
                "behavioral", behavioralWeight,
                "coding", codingWeight);
    }

    private static Integer average(double sum, int n) {
        if (n == 0) {
            return null;
        }
        return (int) Math.round(sum / n);
    }
}
