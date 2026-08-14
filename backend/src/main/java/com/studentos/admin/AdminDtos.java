package com.studentos.admin;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class AdminDtos {
    private AdminDtos() { }

    public record Dashboard(
            long totalUsers, long activeUsers, long suspendedUsers, long students, long alumni,
            long mentors, long communities, long posts, long reports, long pendingReports,
            long opportunities, long activeOpportunities, long applications, long placedStudents,
            long unreadAdministrativeAlerts, List<AuditView> recentActivity) { }

    public record UserView(Long id, String name, String email, String phone, String role, String status,
                           boolean emailVerified, boolean phoneVerified, LocalDateTime createdAt,
                           LocalDateTime lastLoginAt) { }

    public record UserDetail(UserView user, Integer graduationYear, String careerGoal, String currentRole,
                             String company, int profileCompletion, long posts, long reports,
                             long connections, long applications, String placementStatus) { }

    public record StatusRequest(@Size(max = 1000) String reason, @Min(1) Integer durationDays) { }
    public record RoleRequest(@NotBlank String role) { }

    public record RoleView(String role, String description, long userCount) { }

    public record AdminNotificationRequest(
            @NotBlank(message = "Title is required") @Size(max = 180) String title,
            @NotBlank(message = "Message is required") @Size(max = 5000) String message,
            @NotBlank(message = "Audience is required") String audience,
            Long referenceId,
            String referenceType,
            List<Long> userIds) { }

    public record AIAnalyticsView(
            long totalRequests,
            long requestsToday,
            long thumbsUpFeedback,
            long thumbsDownFeedback,
            Map<String, Long> requestsByIntent,
            double averageDailyTokens) { }

    public record CommunityView(Long id, String name, String description, String category, String owner,
                                String status, long members, long posts, long reports, LocalDateTime createdAt) { }
    public record ModerationRequest(@Size(max = 1000) String reason) { }
    public record PostView(Long id, Long authorId, String author, String content, String type,
                           Long communityId, boolean hidden, long reports, LocalDateTime createdAt) { }
    public record CommentView(Long id, Long postId, Long authorId, String author, String content,
                              boolean hidden, long reports, LocalDateTime createdAt) { }
    public record ReportView(Long id, Long reporterId, String reporter, String targetType, Long targetId,
                             String reason, String status, Long assignedModeratorId, LocalDateTime createdAt,
                             LocalDateTime reviewedAt, LocalDateTime resolvedAt, String resolutionAction,
                             String resolutionNotes, Long version) { }
    public record ResolveReportRequest(@NotBlank String action, @Size(max = 2000) String notes) { }
    public record AssignReportRequest(@NotNull Long moderatorId) { }

    public record AnnouncementRequest(@NotBlank @Size(max = 180) String title,
                                      @NotBlank @Size(max = 10000) String content,
                                      @NotBlank String type, @NotBlank String targetAudience,
                                      Long communityId, LocalDateTime expiresAt) { }
    public record AnnouncementView(Long id, String title, String content, String type, String targetAudience,
                                   Long communityId, Long createdBy, String status, LocalDateTime publishedAt,
                                   LocalDateTime expiresAt, LocalDateTime createdAt, LocalDateTime updatedAt) { }

    public record OpportunityRequest(@NotBlank @Size(max = 200) String title,
                                     @NotBlank @Size(max = 10000) String description,
                                     @NotBlank String type, Long companyId,
                                     @NotBlank @Size(max = 150) String role,
                                     @NotBlank @Size(max = 150) String location,
                                     boolean remote, String employmentType, String experienceLevel,
                                     @PositiveOrZero BigDecimal salaryMin, @PositiveOrZero BigDecimal salaryMax,
                                     @Size(max = 10) String currency, @Size(max = 500) String applicationUrl,
                                     @NotNull LocalDateTime applicationDeadline) { }
    public record OpportunityView(Long id, String title, String description, String type, Long companyId,
                                  String role, String location, boolean remote, String status,
                                  LocalDateTime deadline, LocalDateTime publishedAt, long applications) { }

    public record AuditView(Long id, Long actorId, String actorRole, String action, String targetType,
                            Long targetId, String description, String ipAddress, LocalDateTime createdAt) { }
    public record SettingRequest(@NotBlank @Size(max = 2000) String value, @Size(max = 500) String description) { }
    public record SettingView(String key, String value, String description, Long updatedBy, LocalDateTime updatedAt) { }
    public record HealthView(String application, String database, LocalDateTime checkedAt) { }
    public record AnalyticsView(Map<String, Object> totals, List<Map<String, Object>> series) { }
}
