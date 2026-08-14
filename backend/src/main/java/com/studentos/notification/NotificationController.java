package com.studentos.notification;

import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationPreferenceService preferenceService;

    public NotificationController(NotificationService notificationService,
                                  NotificationPreferenceService preferenceService) {
        this.notificationService = notificationService;
        this.preferenceService = preferenceService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<NotificationDtos.NotificationView>>> getNotifications(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Boolean unreadOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int boundedSize = Math.min(Math.max(1, size), 50);
        Pageable pageable = PageRequest.of(Math.max(0, page), boundedSize);
        Page<NotificationDtos.NotificationView> notifs = notificationService.getMyNotifications(
                principal.id(), unreadOnly, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(notifs));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<NotificationDtos.UnreadCountView>> getUnreadCount(
            @AuthenticationPrincipal UserPrincipal principal) {
        long count = notificationService.getUnreadCount(principal.id());
        return ResponseEntity.ok(ApiResponse.success(new NotificationDtos.UnreadCountView(count)));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<ApiResponse<Void>> markAsRead(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        notificationService.markAsRead(principal.id(), id);
        return ResponseEntity.ok(ApiResponse.successMessage("Marked as read"));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead(
            @AuthenticationPrincipal UserPrincipal principal) {
        notificationService.markAllAsRead(principal.id());
        return ResponseEntity.ok(ApiResponse.successMessage("All marked as read"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteNotification(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        notificationService.deleteNotification(principal.id(), id);
        return ResponseEntity.ok(ApiResponse.successMessage("Notification deleted"));
    }

    @GetMapping("/preferences")
    public ResponseEntity<ApiResponse<NotificationDtos.NotificationPreferenceDto>> getPreferences(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(preferenceService.getPreferences(principal.id())));
    }

    @PutMapping("/preferences")
    public ResponseEntity<ApiResponse<NotificationDtos.NotificationPreferenceDto>> updatePreferences(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody NotificationDtos.NotificationPreferenceDto dto) {
        return ResponseEntity.ok(ApiResponse.success(preferenceService.updatePreferences(principal.id(), dto)));
    }
}
