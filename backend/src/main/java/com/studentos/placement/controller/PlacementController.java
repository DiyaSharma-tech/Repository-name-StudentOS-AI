package com.studentos.placement.controller;

import com.studentos.common.ApiResponse;
import com.studentos.placement.CompanyMatchService;
import com.studentos.placement.PlacementApplicationService;
import com.studentos.placement.PlacementDriveService;
import com.studentos.placement.PlacementNotificationService;
import com.studentos.placement.PlacementRecommendationService;
import com.studentos.placement.TargetCompanyService;
import com.studentos.placement.dto.ApplicationDTO;
import com.studentos.placement.dto.ApplicationDetailDTO;
import com.studentos.placement.dto.CompanyMatchDTO;
import com.studentos.placement.dto.CompanyTargetDTO;
import com.studentos.placement.dto.EligibilityDTO;
import com.studentos.placement.dto.NotificationDTO;
import com.studentos.placement.dto.PlacementDriveDTO;
import com.studentos.placement.dto.PlacementRecommendationDTO;
import com.studentos.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Student-facing placement module (US-PLACE-05/06/07/08/13/14/15/16).
 *
 * A student can: browse drives, check eligibility, apply, withdraw, track
 * their application pipeline, read recommendations and company match
 * scores, and maintain a target-company watchlist. Everything else (status
 * changes, rounds, offers, drive management) is an authorized workflow
 * under /api/admin/placement/** and is unreachable from this controller.
 */
@RestController
@RequestMapping("/api/placement")
public class PlacementController {

    private final PlacementDriveService driveService;
    private final PlacementApplicationService applicationService;
    private final PlacementNotificationService notificationService;
    private final PlacementRecommendationService recommendationService;
    private final CompanyMatchService companyMatchService;
    private final TargetCompanyService targetCompanyService;

    public PlacementController(PlacementDriveService driveService,
                               PlacementApplicationService applicationService,
                               PlacementNotificationService notificationService,
                               PlacementRecommendationService recommendationService,
                               CompanyMatchService companyMatchService,
                               TargetCompanyService targetCompanyService) {
        this.driveService = driveService;
        this.applicationService = applicationService;
        this.notificationService = notificationService;
        this.recommendationService = recommendationService;
        this.companyMatchService = companyMatchService;
        this.targetCompanyService = targetCompanyService;
    }

    // ------------------------------------------------------------------
    // Drives
    // ------------------------------------------------------------------

    @GetMapping("/drives")
    public ApiResponse<Page<PlacementDriveDTO>> drives(@AuthenticationPrincipal UserPrincipal principal,
                                                       @RequestParam(required = false) String company,
                                                       @RequestParam(required = false) String role,
                                                       @RequestParam(required = false) String location,
                                                       @RequestParam(required = false) String status,
                                                       @RequestParam(defaultValue = "false") boolean eligibleOnly,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(driveService.listDrives(principal.id(), company, role, location,
                status, eligibleOnly, page, size));
    }

    @GetMapping("/drives/{driveId}")
    public ApiResponse<PlacementDriveDTO> driveDetail(@AuthenticationPrincipal UserPrincipal principal,
                                                      @PathVariable Long driveId) {
        return ApiResponse.success(driveService.driveDetail(principal.id(), driveId));
    }

    @GetMapping("/drives/{driveId}/eligibility")
    public ApiResponse<EligibilityDTO> eligibility(@AuthenticationPrincipal UserPrincipal principal,
                                                   @PathVariable Long driveId) {
        return ApiResponse.success(driveService.driveEligibility(principal.id(), driveId));
    }

    // ------------------------------------------------------------------
    // Applications
    // ------------------------------------------------------------------

    @PostMapping("/drives/{driveId}/apply")
    public ApiResponse<ApplicationDTO> apply(@AuthenticationPrincipal UserPrincipal principal,
                                             @PathVariable Long driveId) {
        return ApiResponse.success(applicationService.apply(principal.id(), driveId));
    }

    @PostMapping("/applications/{applicationId}/withdraw")
    public ApiResponse<Void> withdraw(@AuthenticationPrincipal UserPrincipal principal,
                                      @PathVariable Long applicationId) {
        applicationService.withdraw(principal.id(), applicationId);
        return ApiResponse.successMessage("Application withdrawn");
    }

    @GetMapping("/applications")
    public ApiResponse<List<ApplicationDTO>> myApplications(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(applicationService.listFor(principal.id()));
    }

    @GetMapping("/applications/{applicationId}")
    public ApiResponse<ApplicationDetailDTO> applicationDetail(@AuthenticationPrincipal UserPrincipal principal,
                                                               @PathVariable Long applicationId) {
        return ApiResponse.success(applicationService.detailFor(principal.id(), applicationId));
    }

    // ------------------------------------------------------------------
    // Recommendations, match, and target companies
    // ------------------------------------------------------------------

    @GetMapping("/recommendations")
    public ApiResponse<PlacementRecommendationDTO> recommendations(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(recommendationService.recommend(principal.id()));
    }

    @GetMapping("/companies/{companyId}/match")
    public ApiResponse<CompanyMatchDTO> companyMatch(@AuthenticationPrincipal UserPrincipal principal,
                                                     @PathVariable Long companyId) {
        return ApiResponse.success(companyMatchService.match(principal.id(), companyId));
    }

    @GetMapping("/targets")
    public ApiResponse<List<CompanyTargetDTO>> targets(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(targetCompanyService.listFor(principal.id()));
    }

    @PostMapping("/targets/{companyId}")
    public ApiResponse<CompanyTargetDTO> addTarget(@AuthenticationPrincipal UserPrincipal principal,
                                                   @PathVariable Long companyId) {
        return ApiResponse.success(targetCompanyService.add(principal.id(), companyId));
    }

    @DeleteMapping("/targets/{companyId}")
    public ApiResponse<Void> removeTarget(@AuthenticationPrincipal UserPrincipal principal,
                                          @PathVariable Long companyId) {
        targetCompanyService.remove(principal.id(), companyId);
        return ApiResponse.successMessage("Target company removed");
    }

    // ------------------------------------------------------------------
    // Notifications
    // ------------------------------------------------------------------

    @GetMapping("/notifications")
    public ApiResponse<List<NotificationDTO>> notifications(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(notificationService.recentFor(principal.id()));
    }

    @GetMapping("/notifications/unread-count")
    public ApiResponse<Long> unreadCount(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(notificationService.unreadCount(principal.id()));
    }

    @PutMapping("/notifications/read-all")
    public ApiResponse<Void> markAllRead(@AuthenticationPrincipal UserPrincipal principal) {
        notificationService.markAllRead(principal.id());
        return ApiResponse.successMessage("All notifications marked as read");
    }
}
