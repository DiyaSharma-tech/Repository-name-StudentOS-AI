package com.studentos.notification;

import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/notifications")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PLACEMENT_ADMIN')")
public class AdminNotificationController {

    private final NotificationService notificationService;

    public AdminNotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping("/broadcast")
    public ResponseEntity<ApiResponse<Map<String, Object>>> broadcast(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody NotificationDtos.AdminBroadcastRequest request) {
        int sentCount = notificationService.broadcast(principal.id(), request);
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "sentCount", sentCount,
                "audience", request.audience(),
                "status", "DELIVERED"
        )));
    }
}
