package com.studentos.placement.controller;

import com.studentos.common.ApiResponse;
import com.studentos.placement.PlacementAdminService;
import com.studentos.placement.PlacementApplicationService;
import com.studentos.placement.dto.AdminApplicationDTO;
import com.studentos.placement.dto.AdminDriveDTO;
import com.studentos.placement.dto.ApplicationDetailDTO;
import com.studentos.placement.dto.ApplicationStatusRequest;
import com.studentos.placement.dto.DriveStatusRequest;
import com.studentos.placement.dto.DriveUpsertRequest;
import com.studentos.placement.dto.OfferCreateRequest;
import com.studentos.placement.dto.OfferStatusRequest;
import com.studentos.placement.dto.PlacementDashboardDTO;
import com.studentos.placement.dto.RoundScheduleRequest;
import com.studentos.placement.dto.RoundUpdateRequest;
import com.studentos.placement.entity.PlacementDrive;
import com.studentos.placement.entity.PlacementInterviewRound;
import com.studentos.placement.entity.PlacementOffer;
import com.studentos.placement.entity.PlacementApplication;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Placement office / admin workflows (sections 25-34, 53, 65-66).
 *
 * The security config gates the whole /api/admin/** tree to ADMIN. These
 * are the ONLY endpoints that can move an application through the workflow
 * (shortlist, assessment, interview, selected, offer, rejection) or manage
 * drives. Students never reach this surface.
 */
@RestController
@RequestMapping("/api/admin/placement")
public class PlacementAdminController {

    private final PlacementAdminService adminService;
    private final PlacementApplicationService applicationService;

    public PlacementAdminController(PlacementAdminService adminService,
                                    PlacementApplicationService applicationService) {
        this.adminService = adminService;
        this.applicationService = applicationService;
    }

    // ------------------------------------------------------------------
    // Drive lifecycle
    // ------------------------------------------------------------------

    @GetMapping("/drives")
    public ApiResponse<List<AdminDriveDTO>> allDrives() {
        return ApiResponse.success(adminService.listAllDrives());
    }

    @PostMapping("/drives")
    public ApiResponse<PlacementDrive> createDrive(@Valid @RequestBody DriveUpsertRequest request) {
        return ApiResponse.success(adminService.createDrive(request));
    }

    @PutMapping("/drives/{driveId}")
    public ApiResponse<PlacementDrive> updateDrive(@PathVariable Long driveId,
                                                   @Valid @RequestBody DriveUpsertRequest request) {
        return ApiResponse.success(adminService.updateDrive(driveId, request));
    }

    @PutMapping("/drives/{driveId}/status")
    public ApiResponse<PlacementDrive> changeDriveStatus(@PathVariable Long driveId,
                                                         @Valid @RequestBody DriveStatusRequest request) {
        return ApiResponse.success(adminService.changeDriveStatus(driveId, request.status()));
    }

    @DeleteMapping("/drives/{driveId}")
    public ApiResponse<Void> deleteDrive(@PathVariable Long driveId) {
        adminService.deleteDrive(driveId);
        return ApiResponse.successMessage("Placement drive deleted");
    }

    // ------------------------------------------------------------------
    // Candidate pipeline
    // ------------------------------------------------------------------

    @GetMapping("/applications")
    public ApiResponse<List<AdminApplicationDTO>> applications(@RequestParam(required = false) Long driveId,
                                                               @RequestParam(required = false) String status) {
        return ApiResponse.success(adminService.listApplications(driveId, status));
    }

    @GetMapping("/applications/{applicationId}")
    public ApiResponse<ApplicationDetailDTO> applicationDetail(@PathVariable Long applicationId) {
        return ApiResponse.success(applicationService.adminDetail(applicationId));
    }

    @PutMapping("/applications/{applicationId}/status")
    public ApiResponse<PlacementApplication> changeStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId,
            @Valid @RequestBody ApplicationStatusRequest request) {
        return ApiResponse.success(applicationService.changeStatus(applicationId,
                parseApplicationStatus(request.status()), request.notes(), principal.name()));
    }

    @PostMapping("/applications/{applicationId}/rounds")
    public ApiResponse<PlacementInterviewRound> scheduleRound(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId,
            @Valid @RequestBody RoundScheduleRequest request) {
        return ApiResponse.success(applicationService.scheduleRound(applicationId,
                parseRoundType(request.type()), request.scheduledAt(), principal.name()));
    }

    @PutMapping("/rounds/{roundId}")
    public ApiResponse<PlacementInterviewRound> updateRound(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long roundId,
            @Valid @RequestBody RoundUpdateRequest request) {
        return ApiResponse.success(applicationService.updateRound(roundId, principal.id(),
                parseRoundStatus(request.status()), request.result(), request.feedback()));
    }

    @PostMapping("/applications/{applicationId}/offer")
    public ApiResponse<PlacementOffer> createOffer(@PathVariable Long applicationId,
                                                   @Valid @RequestBody OfferCreateRequest request) {
        return ApiResponse.success(applicationService.createOffer(applicationId, request.role(),
                request.salary(), request.location(), request.offerDate(), request.joiningDate()));
    }

    @PutMapping("/offers/{offerId}/status")
    public ApiResponse<PlacementOffer> updateOffer(@PathVariable Long offerId,
                                                   @Valid @RequestBody OfferStatusRequest request) {
        return ApiResponse.success(applicationService.updateOffer(offerId,
                parseOfferStatus(request.status())));
    }

    // ------------------------------------------------------------------
    // Dashboard
    // ------------------------------------------------------------------

    @GetMapping("/dashboard")
    public ApiResponse<PlacementDashboardDTO> dashboard() {
        return ApiResponse.success(adminService.dashboard());
    }

    // ------------------------------------------------------------------
    // Enum parsing (400 instead of 500 for bad values)
    // ------------------------------------------------------------------

    private static PlacementApplication.Status parseApplicationStatus(String status) {
        try {
            return PlacementApplication.Status.valueOf(status.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid application status: " + status);
        }
    }

    private static PlacementInterviewRound.RoundType parseRoundType(String type) {
        try {
            return PlacementInterviewRound.RoundType.valueOf(type.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid round type: " + type);
        }
    }

    private static PlacementInterviewRound.RoundStatus parseRoundStatus(String status) {
        try {
            return PlacementInterviewRound.RoundStatus.valueOf(status.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid round status: " + status);
        }
    }

    private static PlacementOffer.OfferStatus parseOfferStatus(String status) {
        try {
            return PlacementOffer.OfferStatus.valueOf(status.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid offer status: " + status);
        }
    }
}
