package com.studentos.notification;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public class NotificationDtos {

    public record NotificationView(
            Long id,
            Long userId,
            NotificationType type,
            String title,
            String message,
            NotificationPriority priority,
            String entityType,
            Long entityId,
            String actionUrl,
            boolean isRead,
            LocalDateTime readAt,
            LocalDateTime createdAt,
            LocalDateTime expiresAt
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record NotificationPreferenceDto(
            boolean opportunityEnabled,
            boolean applicationEnabled,
            boolean newsEnabled,
            boolean communityEnabled,
            boolean recommendationEnabled,
            boolean aiEnabled,
            boolean emailEnabled,
            boolean pushEnabled
    ) {}

    public record UnreadCountView(
            long count
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AdminBroadcastRequest(
            @NotBlank(message = "Audience is required (e.g. ALL_USERS, STUDENTS, ADMINS)")
            String audience,
            @NotBlank(message = "Title is required")
            String title,
            @NotBlank(message = "Message is required")
            String message,
            NotificationPriority priority,
            String actionUrl
    ) {}
}
