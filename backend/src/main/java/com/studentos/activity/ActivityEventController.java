package com.studentos.activity;

import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/activity")
public class ActivityEventController {

    private final ActivityEventService activityEventService;

    public ActivityEventController(ActivityEventService activityEventService) {
        this.activityEventService = activityEventService;
    }

    @PostMapping("/events")
    public ResponseEntity<ApiResponse<Void>> recordEvent(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ActivityDtos.ClientActivityRequest request,
            HttpServletRequest httpRequest) {
        String clientIp = httpRequest != null ? httpRequest.getRemoteAddr() : null;
        activityEventService.recordClientEvent(principal.id(), request, clientIp);
        return ResponseEntity.ok(ApiResponse.successMessage("Activity recorded"));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Page<ActivityDtos.ActivityEventView>>> getMyActivity(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) ActivityEventType eventType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int boundedSize = Math.min(Math.max(1, size), 50);
        Pageable pageable = PageRequest.of(Math.max(0, page), boundedSize);
        Page<ActivityDtos.ActivityEventView> timeline = activityEventService.getUserActivityTimeline(
                principal.id(), eventType, null, null, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(timeline));
    }

    @GetMapping("/admin/analytics")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PLACEMENT_ADMIN')")
    public ResponseEntity<ApiResponse<ActivityDtos.ActivityAnalyticsView>> getAdminAnalytics() {
        return ResponseEntity.ok(ApiResponse.success(activityEventService.getAdminAnalytics()));
    }
}
