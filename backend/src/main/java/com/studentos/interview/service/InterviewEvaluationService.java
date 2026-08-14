package com.studentos.interview.service;

import com.studentos.interview.context.InterviewContext;
import com.studentos.interview.dto.AnswerFeedbackDTO;
import com.studentos.interview.entity.InterviewAnswer;
import com.studentos.interview.entity.InterviewFeedback;
import com.studentos.interview.entity.InterviewQuestion;
import com.studentos.interview.provider.InterviewAIService;
import com.studentos.interview.repository.InterviewFeedbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Runs the AI evaluation of one answer and persists the structured feedback.
 * Scores are validated and clamped by the AI service before they are stored.
 */
@Service
public class InterviewEvaluationService {

    private final InterviewAIService aiService;
    private final InterviewFeedbackRepository feedbackRepository;

    public InterviewEvaluationService(InterviewAIService aiService,
                                      InterviewFeedbackRepository feedbackRepository) {
        this.aiService = aiService;
        this.feedbackRepository = feedbackRepository;
    }

    @Transactional
    public InterviewFeedback evaluateAndSave(Long userId, InterviewContext context, InterviewQuestion question,
                                             InterviewAnswer answer,
                                             InterviewAIService.CodingExecutionInfo executionInfo) {
        boolean isCoding = question.getQuestionType() == InterviewQuestion.QuestionType.CODING;
        InterviewAIService.EvaluationResult result = aiService.evaluateAnswer(
                context, question, answer.getAnswerText(), answer.getAnswerSource().name(), isCoding, executionInfo);

        InterviewFeedback feedback = new InterviewFeedback();
        feedback.setAnswerId(answer.getId());
        feedback.setTechnicalScore(result.technicalScore());
        feedback.setCommunicationScore(result.communicationScore());
        feedback.setRelevanceScore(result.relevanceScore());
        feedback.setClarityScore(result.clarityScore());
        feedback.setConfidenceScore(result.confidenceScore());
        feedback.setStructureScore(result.structureScore());
        feedback.setOverallScore(result.overallScore());
        feedback.setStrengths(toJson(result.strengths()));
        feedback.setWeaknesses(toJson(result.weaknesses()));
        feedback.setImprovementSuggestions(toJson(result.improvementSuggestions()));
        feedback.setAiFeedback(result.feedback());
        return feedbackRepository.save(feedback);
    }

    @Transactional(readOnly = true)
    public AnswerFeedbackDTO toDTO(InterviewQuestion question, InterviewAnswer answer, InterviewFeedback feedback) {
        return new AnswerFeedbackDTO(
                question.getId(),
                question.getQuestionNumber(),
                question.getQuestionText(),
                question.getQuestionType().name(),
                answer.getAnswerText(),
                answer.getAnswerSource().name(),
                feedback.getTechnicalScore(),
                feedback.getCommunicationScore(),
                feedback.getRelevanceScore(),
                feedback.getClarityScore(),
                feedback.getConfidenceScore(),
                feedback.getStructureScore(),
                feedback.getOverallScore(),
                parseList(feedback.getStrengths()),
                parseList(feedback.getWeaknesses()),
                parseList(feedback.getImprovementSuggestions()),
                feedback.getAiFeedback());
    }

    static String toJson(List<String> values) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append('"').append(values.get(i).replace("\"", "\\\"").replace("\n", " ")).append('"');
        }
        return sb.append(']').toString();
    }

    static List<String> parseList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            String trimmed = json.trim();
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                return new com.fasterxml.jackson.databind.ObjectMapper()
                        .readValue(trimmed, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {});
            }
        } catch (Exception ignored) {
            // fall through to line-based parsing
        }
        return java.util.Arrays.stream(json.split("\n"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
