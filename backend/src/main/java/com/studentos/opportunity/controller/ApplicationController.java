package com.studentos.opportunity.controller;

import com.studentos.common.ApiResponse;
import com.studentos.opportunity.OpportunityApplicationService;
import com.studentos.opportunity.dto.ApplicationPreparationDTO;
import com.studentos.opportunity.dto.OpportunityApplicationDTO;
import com.studentos.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Dedicated Application Tracking API for students (/api/applications).
 */
@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final OpportunityApplicationService applicationService;

    public ApplicationController(OpportunityApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping("/my")
    public ApiResponse<List<OpportunityApplicationDTO>> myApplications(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(applicationService.listFor(principal.id()));
    }

    @GetMapping
    public ApiResponse<Page<OpportunityApplicationDTO>> listApplicationsPaged(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(applicationService.listFor(principal.id(), status, page, size));
    }

    @PostMapping
    public ApiResponse<OpportunityApplicationService.ApplyResult> createApplication(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody OpportunityApplicationService.CreateRequest request) {
        if (request == null || request.opportunityId() == null) {
            throw new com.studentos.common.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST,
                    "opportunityId is required");
        }
        OpportunityApplicationService.ApplyRequest applyRequest =
                new OpportunityApplicationService.ApplyRequest(request.resumeId(), request.coverLetter());
        return ApiResponse.success(applicationService.apply(principal.id(), request.opportunityId(), applyRequest));
    }

    @GetMapping("/{applicationId}")
    public ApiResponse<OpportunityApplicationDTO> getApplication(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId) {
        return ApiResponse.success(applicationService.detailFor(principal.id(), applicationId));
    }

    @PostMapping("/{applicationId}/withdraw")
    public ApiResponse<OpportunityApplicationDTO> withdrawApplication(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId) {
        return ApiResponse.success(applicationService.withdraw(principal.id(), applicationId));
    }

    @PatchMapping("/{applicationId}")
    public ApiResponse<OpportunityApplicationDTO> patchApplication(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId,
            @RequestBody OpportunityApplicationService.PatchRequest request) {
        return ApiResponse.success(applicationService.patch(principal.id(), applicationId, request));
    }

    @PostMapping("/{applicationId}/event")
    public ApiResponse<OpportunityApplicationDTO> recordEvent(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId,
            @RequestBody OpportunityApplicationService.EventRequest request) {
        return ApiResponse.success(applicationService.addEvent(principal.id(), applicationId, request));
    }

    @PostMapping("/{applicationId}/prepare")
    public ApiResponse<ApplicationPreparationDTO> prepareApplication(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId) {
        return ApiResponse.success(applicationService.prepare(principal.id(), applicationId));
    }

    @GetMapping("/{applicationId}/history")
    public ApiResponse<List<OpportunityApplicationDTO.HistoryEntry>> getApplicationHistory(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId) {
        return ApiResponse.success(applicationService.historyFor(principal.id(), applicationId, principal));
    }
}
