package com.studentos.interview.service;

import com.studentos.ai.service.AIUsageService;
import com.studentos.aithics.AiUnavailableException;
import com.studentos.interview.context.InterviewContext;
import com.studentos.interview.dto.AnswerFeedbackDTO;
import com.studentos.interview.dto.AnswerSubmissionResultDTO;
import com.studentos.interview.dto.CreateInterviewRequest;
import com.studentos.interview.dto.CurrentQuestionDTO;
import com.studentos.interview.dto.InterviewDTO;
import com.studentos.interview.dto.InterviewResultDTO;
import com.studentos.interview.entity.InterviewAnswer;
import com.studentos.interview.entity.InterviewFeedback;
import com.studentos.interview.entity.InterviewQuestion;
import com.studentos.interview.entity.InterviewScore;
import com.studentos.interview.entity.MockInterview;
import com.studentos.interview.provider.InterviewAIService;
import com.studentos.interview.repository.InterviewAnswerRepository;
import com.studentos.interview.repository.InterviewFeedbackRepository;
import com.studentos.interview.repository.InterviewQuestionRepository;
import com.studentos.interview.repository.InterviewScoreRepository;
import com.studentos.interview.repository.MockInterviewRepository;
import com.studentos.notification.EventNotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Orchestrates the mock interview lifecycle:
 *   1. start - rate limited, context built from real student data, questions
 *      generated (AI or real Part 6 coding problems) and stored.
 *   2. submitAnswer - answer saved first, then AI evaluation (rate limited);
 *      on provider failure the answer is kept and the user may retry.
 *   3. finish - deterministic final scoring + readiness, roadmap integration,
 *      score history for analytics.
 */
@Service
public class InterviewService {

    private static final Logger log = LoggerFactory.getLogger(InterviewService.class);

    private final MockInterviewRepository interviewRepository;
    private final InterviewQuestionRepository questionRepository;
    private final InterviewAnswerRepository answerRepository;
    private final InterviewFeedbackRepository feedbackRepository;
    private final InterviewScoreRepository scoreRepository;

    private final InterviewContextService contextService;
    private final InterviewQuestionService questionService;
    private final InterviewEvaluationService evaluationService;
    private final InterviewScoringService scoringService;
    private final InterviewRateLimitService rateLimitService;
    private final RoadmapInterviewSync roadmapSync;
    private final AIUsageService aiUsageService;
    private final EventNotificationService eventNotificationService;

    public InterviewService(MockInterviewRepository interviewRepository,
                            InterviewQuestionRepository questionRepository,
                            InterviewAnswerRepository answerRepository,
                            InterviewFeedbackRepository feedbackRepository,
                            InterviewScoreRepository scoreRepository,
                            InterviewContextService contextService,
                            InterviewQuestionService questionService,
                            InterviewEvaluationService evaluationService,
                            InterviewScoringService scoringService,
                            InterviewRateLimitService rateLimitService,
                            RoadmapInterviewSync roadmapSync,
                            AIUsageService aiUsageService,
                            EventNotificationService eventNotificationService) {
        this.interviewRepository = interviewRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.feedbackRepository = feedbackRepository;
        this.scoreRepository = scoreRepository;
        this.contextService = contextService;
        this.questionService = questionService;
        this.evaluationService = evaluationService;
        this.scoringService = scoringService;
        this.rateLimitService = rateLimitService;
        this.roadmapSync = roadmapSync;
        this.aiUsageService = aiUsageService;
        this.eventNotificationService = eventNotificationService;
    }

    /* ------------------------------------------------------------------
     * Start
     * ---------------------------------------------------------------- */

    @Transactional
    public InterviewDTO start(Long userId, CreateInterviewRequest request) {
        if (rateLimitService.record(userId) < 0) {
            throw new com.studentos.aithics.RateLimitException(
                    "You have reached the mock interview limit. Try again in a few hours.");
        }
        MockInterview.InterviewType type = parseType(request.interviewType());
        MockInterview.Difficulty difficulty = parseDifficulty(request.difficulty());
        int count = request.numberOfQuestions() == null ? 10 : request.numberOfQuestions();

        MockInterview interview = new MockInterview();
        interview.setUserId(userId);
        interview.setTitle(typeTitle(type, request.role()));
        interview.setInterviewType(type);
        interview.setRole(request.role());
        interview.setCompany(request.company());
        interview.setDifficulty(difficulty);
        interview.setTotalQuestions(count);
        interview.setStatus(MockInterview.Status.CREATED);
        interview = interviewRepository.save(interview);

        InterviewContext context = contextService.build(userId, interview);
        questionService.generateAndSave(interview, context);
        interview.setStatus(MockInterview.Status.IN_PROGRESS);
        interview.setStartedAt(LocalDateTime.now());
        interview = interviewRepository.save(interview);

        aiUsageService.record(userId, 400 + count * 120L);
        return toDTO(interview);
    }

    /* ------------------------------------------------------------------
     * Session
     * ---------------------------------------------------------------- */

    @Transactional(readOnly = true)
    public CurrentQuestionDTO currentQuestion(Long userId, Long interviewId, int questionNumber) {
        MockInterview interview = owned(interviewId, userId);
        List<InterviewQuestion> questions = questionsOf(interviewId);
        int index = questionNumber >= 1 ? questionNumber - 1 : interview.getCurrentQuestion();
        if (index < 0 || index >= questions.size()) {
            return null;
        }
        InterviewQuestion q = questions.get(index);
        return new CurrentQuestionDTO(
                interviewId, q.getQuestionNumber(), questions.size(),
                q.getQuestionText(), q.getQuestionType().name(), q.getDifficulty(),
                q.getTopic(), q.getProblemId(), null, null, null, null, null);
    }

    /* ------------------------------------------------------------------
     * Answer submission
     * ---------------------------------------------------------------- */

    @Transactional
    public AnswerSubmissionResultDTO submitAnswer(Long userId, Long interviewId, int questionNumber,
                                                  String answerText, String answerSource) {
        MockInterview interview = owned(interviewId, userId);
        if (interview.getStatus() != MockInterview.Status.IN_PROGRESS) {
            throw new IllegalStateException("This interview is not in progress.");
        }
        InterviewQuestion question = questionRepository
                .findByInterviewIdAndQuestionNumber(interviewId, questionNumber)
                .orElseThrow(() -> new com.studentos.common.ResourceNotFoundException("Question not found"));
        if (answerRepository.findByQuestionId(question.getId()).isPresent()) {
            throw new IllegalStateException("This question was already answered.");
        }

        InterviewAnswer answer = new InterviewAnswer();
        answer.setQuestionId(question.getId());
        answer.setUserId(userId);
        answer.setAnswerText(answerText);
        answer.setAnswerSource(InterviewAnswer.AnswerSource.valueOf(answerSource.toUpperCase()));
        answer = answerRepository.save(answer);

        // Rate limit only the AI evaluation; the answer stays saved either way.
        int remaining = rateLimitService.record(userId);
        if (remaining < 0) {
            throw new com.studentos.aithics.RateLimitException(
                    "Answer saved, but the daily evaluation limit was reached. Finish the interview to get your overall result.");
        }

        InterviewContext context = contextService.build(userId, interview);
        InterviewFeedback feedback;
        try {
            feedback = evaluationService.evaluateAndSave(
                    userId, context, question, answer, null);
            aiUsageService.record(userId, 600L);
        } catch (AiUnavailableException e) {
            log.warn("Evaluation failed for interview {} question {}: {}", interviewId, questionNumber, e.getMessage());
            throw new com.studentos.aithics.AiUnavailableException(
                    "Your answer was saved, but the AI could not evaluate it right now. Try submitting again.");
        }

        interview.setCurrentQuestion(Math.max(interview.getCurrentQuestion(), questionNumber));
        interviewRepository.save(interview);

        boolean nextAvailable = questionNumber < interview.getTotalQuestions();
        CurrentQuestionDTO next = nextAvailable ? currentQuestion(userId, interviewId, questionNumber + 1) : null;
        return new AnswerSubmissionResultDTO(evaluationService.toDTO(question, answer, feedback), nextAvailable, next);
    }

    /* ------------------------------------------------------------------
     * Finish
     * ---------------------------------------------------------------- */

    @Transactional
    public InterviewResultDTO finish(Long userId, Long interviewId) {
        MockInterview interview = owned(interviewId, userId);
        List<InterviewQuestion> questions = questionsOf(interviewId);
        List<InterviewAnswer> answers = answerRepository.findByQuestionIdIn(
                questions.stream().map(InterviewQuestion::getId).toList());
        List<InterviewFeedback> feedbacks = feedbackRepository.findByAnswerIdIn(
                answers.stream().map(InterviewAnswer::getId).toList());

        Map<Long, InterviewFeedback> feedbackByQuestion = new HashMap<>();
        Map<Long, InterviewAnswer> answersByQuestion = new HashMap<>();
        for (InterviewAnswer a : answers) {
            answersByQuestion.put(a.getQuestionId(), a);
        }
        for (InterviewFeedback f : feedbacks) {
            InterviewAnswer a = answers.stream().filter(x -> x.getId().equals(f.getAnswerId())).findFirst().orElse(null);
            if (a != null) {
                feedbackByQuestion.put(a.getQuestionId(), f);
            }
        }

        int[] dims = scoringService.computeDimensions(questions, feedbackByQuestion, interview.getInterviewType());
        int overall = dims[4];
        Integer previous = previousOverall(userId, interviewId);
        int readiness = scoringService.computeReadiness(overall, previous);
        String readinessLabel = scoringService.readinessLabel(readiness);

        interview.setStatus(MockInterview.Status.COMPLETED);
        interview.setOverallScore(overall);
        interview.setReadiness(readinessLabel);
        interview.setCompletedAt(LocalDateTime.now());
        interviewRepository.save(interview);

        InterviewScore score = new InterviewScore();
        score.setInterviewId(interviewId);
        score.setUserId(userId);
        score.setInterviewType(interview.getInterviewType());
        score.setTopic(questions.isEmpty() ? null : questions.get(0).getTopic());
        score.setTechnicalScore(dims[0] >= 0 ? dims[0] : null);
        score.setCommunicationScore(dims[1] >= 0 ? dims[1] : null);
        score.setBehavioralScore(dims[2] >= 0 ? dims[2] : null);
        score.setCodingScore(dims[3] >= 0 ? dims[3] : null);
        score.setOverallScore(overall);
        score.setReadinessScore(readiness);
        score.setCompletedAt(LocalDateTime.now());
        score = scoreRepository.save(score);

        roadmapSync.syncFromInterview(userId, score);
        eventNotificationService.mockInterviewCompleted(userId, interviewId, interview.getTitle(), overall);

        return toResultDTO(interview, score, questions, answersByQuestion, feedbackByQuestion);
    }

    /* ------------------------------------------------------------------
     * History / results
     * ---------------------------------------------------------------- */

    @Transactional(readOnly = true)
    public List<InterviewDTO> history(Long userId) {
        return interviewRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public InterviewResultDTO result(Long userId, Long interviewId) {
        MockInterview interview = owned(interviewId, userId);
        List<InterviewQuestion> questions = questionsOf(interviewId);
        List<InterviewAnswer> answers = answerRepository.findByQuestionIdIn(
                questions.stream().map(InterviewQuestion::getId).toList());
        List<InterviewFeedback> feedbacks = feedbackRepository.findByAnswerIdIn(
                answers.stream().map(InterviewAnswer::getId).toList());
        InterviewScore score = scoreRepository.findByInterviewId(interviewId).orElse(null);

        Map<Long, InterviewAnswer> answersByQuestion = new HashMap<>();
        for (InterviewAnswer a : answers) {
            answersByQuestion.put(a.getQuestionId(), a);
        }
        Map<Long, InterviewFeedback> feedbackByQuestion = new HashMap<>();
        for (InterviewFeedback f : feedbacks) {
            InterviewAnswer a = answers.stream().filter(x -> x.getId().equals(f.getAnswerId())).findFirst().orElse(null);
            if (a != null) {
                feedbackByQuestion.put(a.getQuestionId(), f);
            }
        }
        return toResultDTO(interview, score, questions, answersByQuestion, feedbackByQuestion);
    }

    @Transactional
    public void abort(Long userId, Long interviewId) {
        MockInterview interview = owned(interviewId, userId);
        if (interview.getStatus() == MockInterview.Status.IN_PROGRESS) {
            interview.setStatus(MockInterview.Status.ABANDONED);
            interviewRepository.save(interview);
        }
    }

    /* ------------------------------------------------------------------
     * Helpers
     * ---------------------------------------------------------------- */

    private MockInterview owned(Long interviewId, Long userId) {
        return interviewRepository.findByIdAndUserId(interviewId, userId)
                .orElseThrow(() -> new com.studentos.common.ResourceNotFoundException("Interview not found"));
    }

    private List<InterviewQuestion> questionsOf(Long interviewId) {
        return questionRepository.findByInterviewIdOrderByQuestionNumberAsc(interviewId);
    }

    private Integer previousOverall(Long userId, Long interviewId) {
        List<InterviewScore> scores = scoreRepository.findFirst2ByUserIdOrderByCompletedAtDesc(userId);
        for (InterviewScore s : scores) {
            if (!s.getInterviewId().equals(interviewId)) {
                return s.getOverallScore();
            }
        }
        return null;
    }

    private InterviewDTO toDTO(MockInterview i) {
        return new InterviewDTO(
                i.getId(), i.getTitle(), i.getRole(), i.getCompany(),
                i.getInterviewType().name(), i.getDifficulty().name(), i.getStatus().name(),
                i.getOverallScore(), i.getReadiness(), i.getCurrentQuestion(), i.getTotalQuestions(),
                i.getCompletedAt(), i.getCreatedAt());
    }

    private InterviewResultDTO toResultDTO(MockInterview i, InterviewScore score,
                                           List<InterviewQuestion> questions,
                                           Map<Long, InterviewAnswer> answersByQuestion,
                                           Map<Long, InterviewFeedback> feedbackByQuestion) {
        List<InterviewResultDTO.QuestionReviewDTO> reviews = new ArrayList<>();
        List<String> strengths = new ArrayList<>();
        List<String> weaknesses = new ArrayList<>();
        for (InterviewQuestion q : questions) {
            InterviewAnswer a = answersByQuestion.get(q.getId());
            InterviewFeedback f = feedbackByQuestion.get(q.getId());
            if (f != null) {
                strengths.addAll(InterviewEvaluationService.parseList(f.getStrengths()));
                weaknesses.addAll(InterviewEvaluationService.parseList(f.getWeaknesses()));
            }
            reviews.add(new InterviewResultDTO.QuestionReviewDTO(
                    q.getId(), q.getQuestionNumber(), q.getQuestionText(),
                    q.getQuestionType().name(),
                    a == null ? null : a.getAnswerText(),
                    a == null ? null : a.getAnswerSource().name(),
                    f == null ? null : f.getOverallScore(),
                    f == null ? null : InterviewEvaluationService.parseList(f.getStrengths()),
                    f == null ? null : InterviewEvaluationService.parseList(f.getWeaknesses()),
                    f == null ? null : InterviewEvaluationService.parseList(f.getImprovementSuggestions()),
                    f == null ? null : f.getAiFeedback()));
        }
        return new InterviewResultDTO(
                i.getId(), i.getTitle(), i.getRole(), i.getCompany(),
                i.getInterviewType().name(), i.getDifficulty().name(), i.getStatus().name(),
                score == null ? null : score.getOverallScore(),
                i.getReadiness(),
                score == null ? null : score.getTechnicalScore(),
                score == null ? null : score.getCommunicationScore(),
                score == null ? null : score.getBehavioralScore(),
                score == null ? null : score.getCodingScore(),
                strengths, weaknesses, List.of(), reviews, i.getCompletedAt());
    }

    private static MockInterview.InterviewType parseType(String raw) {
        try {
            return MockInterview.InterviewType.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown interviewType: " + raw);
        }
    }

    private static MockInterview.Difficulty parseDifficulty(String raw) {
        try {
            return MockInterview.Difficulty.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown difficulty: " + raw);
        }
    }

    private static String typeTitle(MockInterview.InterviewType type, String role) {
        return switch (type) {
            case TECHNICAL -> "Technical Interview - " + role;
            case HR -> "HR Interview - " + role;
            case BEHAVIORAL -> "Behavioral Interview - " + role;
            case CODING -> "Coding Interview - " + role;
            case SYSTEM_DESIGN -> "System Design Interview - " + role;
            case PROJECT -> "Project Interview - " + role;
            case MIXED -> "Mixed Interview - " + role;
        };
    }
}
