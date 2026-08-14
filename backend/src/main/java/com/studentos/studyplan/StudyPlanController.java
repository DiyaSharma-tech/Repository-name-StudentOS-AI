package com.studentos.studyplan;

import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/study-plan")
public class StudyPlanController {

    private final StudyPlannerService studyPlanService;

    public StudyPlanController(StudyPlannerService studyPlanService) {
        this.studyPlanService = studyPlanService;
    }

    @GetMapping("/today")
    public ApiResponse<StudyPlanDtos.PlanView> today(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(studyPlanService.today(principal.id()));
    }

    @GetMapping("/week")
    public ApiResponse<StudyPlanDtos.WeekView> week(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(studyPlanService.week(principal.id()));
    }

    @PostMapping("/generate")
    public ApiResponse<StudyPlanDtos.PlanView> generate(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(studyPlanService.generateToday(principal.id()), "Study plan generated");
    }

    @GetMapping("/preferences")
    public ApiResponse<StudyPlanDtos.PreferenceView> preferences(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(studyPlanService.getPreferences(principal.id()));
    }

    @PutMapping("/preferences")
    public ApiResponse<StudyPlanDtos.PreferenceView> updatePreferences(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody StudyPlanDtos.PreferenceRequest request) {
        return ApiResponse.success(studyPlanService.updatePreferences(principal.id(), request));
    }

    @PostMapping("/tasks/{taskId}/start")
    public ApiResponse<StudyPlanDtos.TaskView> start(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long taskId) {
        return ApiResponse.success(studyPlanService.startTask(principal.id(), taskId));
    }

    @PostMapping("/tasks/{taskId}/complete")
    public ApiResponse<StudyPlanDtos.TaskView> complete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long taskId) {
        return ApiResponse.success(studyPlanService.completeTask(principal.id(), taskId));
    }

    @PostMapping("/tasks/{taskId}/skip")
    public ApiResponse<StudyPlanDtos.TaskView> skip(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long taskId,
            @RequestBody(required = false) StudyPlanDtos.SkipRequest request) {
        return ApiResponse.success(studyPlanService.skipTask(
                principal.id(), taskId, request == null ? null : request.reason()));
    }

    @GetMapping("/review")
    public ApiResponse<StudyPlanDtos.ReviewView> review(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(studyPlanService.review(principal.id()));
    }
}
