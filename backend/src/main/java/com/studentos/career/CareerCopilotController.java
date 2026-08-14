package com.studentos.career;

import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/career")
public class CareerCopilotController {

    private final CareerCopilotService service;

    public CareerCopilotController(CareerCopilotService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<CareerDtos.CareerResponse> career(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.build(principal.id()));
    }

    @GetMapping("/readiness")
    public ApiResponse<CareerDtos.CareerReadinessView> readiness(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.build(principal.id()).readiness());
    }

    @GetMapping("/skill-gaps")
    public ApiResponse<CareerDtos.SkillGapView> skillGaps(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.build(principal.id()).skillGap());
    }

    @GetMapping("/recommendations")
    public ApiResponse<CareerDtos.NextActionView> recommendations(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.build(principal.id()).nextBestAction());
    }

    @PostMapping("/ask")
    public ApiResponse<CareerDtos.AskResponse> ask(@AuthenticationPrincipal UserPrincipal principal,
                                                   @RequestBody CareerDtos.AskRequest request) {
        return ApiResponse.success(service.ask(principal.id(), request == null ? null : request.question()));
    }

    @PostMapping("/sync-study-plan")
    public ApiResponse<CareerDtos.NextActionView> syncStudyPlan(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.syncStudyPlan(principal.id()));
    }
}
