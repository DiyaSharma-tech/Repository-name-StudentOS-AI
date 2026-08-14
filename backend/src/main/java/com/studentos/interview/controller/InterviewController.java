package com.studentos.interview.controller;

import com.studentos.common.ApiResponse;
import com.studentos.interview.dto.AnswerSubmissionResultDTO;
import com.studentos.interview.dto.CreateInterviewRequest;
import com.studentos.interview.dto.CurrentQuestionDTO;
import com.studentos.interview.dto.InterviewAnalyticsDTO;
import com.studentos.interview.dto.InterviewDTO;
import com.studentos.interview.dto.InterviewRecommendationDTO;
import com.studentos.interview.dto.InterviewResultDTO;
import com.studentos.interview.dto.SubmitAnswerRequest;
import com.studentos.interview.service.InterviewAnalyticsService;
import com.studentos.interview.service.InterviewRecommendationService;
import com.studentos.interview.service.InterviewService;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {

    private final InterviewService interviewService;
    private final InterviewAnalyticsService analyticsService;
    private final InterviewRecommendationService recommendationService;

    public InterviewController(InterviewService interviewService,
                               InterviewAnalyticsService analyticsService,
                               InterviewRecommendationService recommendationService) {
        this.interviewService = interviewService;
        this.analyticsService = analyticsService;
        this.recommendationService = recommendationService;
    }

    @PostMapping
    public ApiResponse<InterviewDTO> start(@AuthenticationPrincipal UserPrincipal principal,
                                           @Valid @RequestBody CreateInterviewRequest request) {
        return ApiResponse.success(interviewService.start(principal.id(), request));
    }

    @GetMapping("/{interviewId}/current-question")
    public ApiResponse<CurrentQuestionDTO> currentQuestion(@AuthenticationPrincipal UserPrincipal principal,
                                                           @PathVariable Long interviewId,
                                                           @RequestParam(defaultValue = "0") int questionNumber) {
        return ApiResponse.success(interviewService.currentQuestion(principal.id(), interviewId, questionNumber));
    }

    @PostMapping("/{interviewId}/questions/{questionNumber}/answers")
    public ApiResponse<AnswerSubmissionResultDTO> submitAnswer(@AuthenticationPrincipal UserPrincipal principal,
                                                               @PathVariable Long interviewId,
                                                               @PathVariable int questionNumber,
                                                               @Valid @RequestBody SubmitAnswerRequest request) {
        return ApiResponse.success(interviewService.submitAnswer(
                principal.id(), interviewId, questionNumber, request.answerText(), request.answerSource()));
    }

    @PutMapping("/{interviewId}/finish")
    public ApiResponse<InterviewResultDTO> finish(@AuthenticationPrincipal UserPrincipal principal,
                                                  @PathVariable Long interviewId) {
        return ApiResponse.success(interviewService.finish(principal.id(), interviewId));
    }

    @PutMapping("/{interviewId}/abandon")
    public ApiResponse<Void> abandon(@AuthenticationPrincipal UserPrincipal principal,
                                     @PathVariable Long interviewId) {
        interviewService.abort(principal.id(), interviewId);
        return ApiResponse.successMessage("Interview ended");
    }

    @GetMapping("/history")
    public ApiResponse<List<InterviewDTO>> history(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(interviewService.history(principal.id()));
    }

    @GetMapping("/{interviewId}/result")
    public ApiResponse<InterviewResultDTO> result(@AuthenticationPrincipal UserPrincipal principal,
                                                  @PathVariable Long interviewId) {
        return ApiResponse.success(interviewService.result(principal.id(), interviewId));
    }

    /** Analytics for the dashboard widget; pure aggregation, no AI call. */
    @GetMapping("/analytics")
    public ApiResponse<InterviewAnalyticsDTO> analytics(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(analyticsService.getAnalytics(principal.id()));
    }

    /** Deterministic recommendations consumed by the dashboard and AI Mentor. */
    @GetMapping("/recommendations")
    public ApiResponse<InterviewRecommendationDTO> recommendations(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(recommendationService.getRecommendations(principal.id()));
    }
}
