package com.studentos.interview.command;

import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/interview-command-center")
public class InterviewCommandCenterController {
    private final InterviewCommandCenterService service;

    public InterviewCommandCenterController(InterviewCommandCenterService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<InterviewCommandCenterDtos.Dashboard> dashboard(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.dashboard(principal.id()));
    }

    @PostMapping("/start")
    public ApiResponse<InterviewCommandCenterDtos.StartResponse> start(@AuthenticationPrincipal UserPrincipal principal,
                                                                       @RequestBody(required = false) InterviewCommandCenterDtos.StartRequest request) {
        return ApiResponse.success(service.start(principal.id(), request));
    }

    @PostMapping("/retry")
    public ApiResponse<InterviewCommandCenterDtos.StartResponse> retry(@AuthenticationPrincipal UserPrincipal principal,
                                                                       @RequestBody InterviewCommandCenterDtos.RetryRequest request) {
        return ApiResponse.success(service.retry(principal.id(), request));
    }

    @GetMapping("/preparation-plan")
    public ApiResponse<InterviewCommandCenterDtos.PreparationPlan> preparationPlan(@AuthenticationPrincipal UserPrincipal principal,
                                                                                   @RequestParam(required = false) Long applicationId) {
        return ApiResponse.success(service.preparationPlan(principal.id(), applicationId));
    }

    @PostMapping("/coach")
    public ApiResponse<InterviewCommandCenterDtos.CoachResponse> coach(@AuthenticationPrincipal UserPrincipal principal,
                                                                       @RequestBody(required = false) InterviewCommandCenterDtos.CoachRequest request) {
        return ApiResponse.success(service.coach(principal.id(), request));
    }

    @GetMapping("/results/{interviewId}/analysis")
    public ApiResponse<InterviewCommandCenterDtos.ResultAnalysis> analyzeResult(@AuthenticationPrincipal UserPrincipal principal,
                                                                                @PathVariable Long interviewId) {
        return ApiResponse.success(service.analyzeResult(principal.id(), interviewId));
    }
}
