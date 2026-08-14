package com.studentos.admin;

import com.studentos.auth.User;
import com.studentos.common.ApiResponse;
import com.studentos.community.entity.Community;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private static final String GENERAL = "hasAnyRole('SUPER_ADMIN','ADMIN')";
    private static final String MODERATION = "hasAnyRole('SUPER_ADMIN','ADMIN','MODERATOR','CONTENT_MODERATOR')";
    private static final String PLACEMENT = "hasAnyRole('SUPER_ADMIN','ADMIN','PLACEMENT_ADMIN')";

    private final AdminUserService userService;
    private final AdminPlatformService platform;
    private final AuditLogService audit;
    private final com.studentos.opportunity.OpportunityApplicationService opportunityApplicationService;

    public AdminController(AdminUserService userService, AdminPlatformService platform, AuditLogService audit,
                           com.studentos.opportunity.OpportunityApplicationService opportunityApplicationService) {
        this.userService = userService; this.platform = platform; this.audit = audit;
        this.opportunityApplicationService = opportunityApplicationService;
    }

    @GetMapping("/dashboard") @PreAuthorize("isAuthenticated()")
    public ApiResponse<AdminDtos.Dashboard> dashboard() { return ApiResponse.success(platform.dashboard()); }

    @GetMapping("/users") @PreAuthorize(GENERAL)
    public ApiResponse<Page<AdminDtos.UserView>> users(@RequestParam(required = false) String search,
            @RequestParam(required = false) String role, @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer graduationYear, @RequestParam(required = false) String company,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime createdFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime createdTo,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sort, @RequestParam(defaultValue = "desc") String direction) {
        return ApiResponse.success(userService.list(search, role, status, graduationYear, company, createdFrom, createdTo, page, size, sort, direction));
    }
    @GetMapping("/users/{id}") @PreAuthorize(GENERAL) public ApiResponse<AdminDtos.UserDetail> user(@PathVariable Long id) { return ApiResponse.success(userService.detail(id)); }
    @PostMapping("/users/{id}/activate") @PreAuthorize(GENERAL) public ApiResponse<AdminDtos.UserView> activate(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) { return ApiResponse.success(userService.changeStatus(p, id, User.Status.ACTIVE, null, "USER_ACTIVATED")); }
    @PostMapping("/users/{id}/deactivate") @PreAuthorize(GENERAL) public ApiResponse<AdminDtos.UserView> deactivate(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestBody(required = false) @Valid AdminDtos.StatusRequest r) { return ApiResponse.success(userService.changeStatus(p, id, User.Status.DEACTIVATED, r)); }
    @PostMapping("/users/{id}/suspend") @PreAuthorize(GENERAL) public ApiResponse<AdminDtos.UserView> suspend(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestBody @Valid AdminDtos.StatusRequest r) { return ApiResponse.success(userService.changeStatus(p, id, User.Status.SUSPENDED, r)); }
    @PostMapping("/users/{id}/restore") @PreAuthorize(GENERAL) public ApiResponse<AdminDtos.UserView> restore(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) { return ApiResponse.success(userService.changeStatus(p, id, User.Status.ACTIVE, null, "USER_RESTORED")); }
    @PostMapping("/users/{id}/ban") @PreAuthorize("hasRole('SUPER_ADMIN')") public ApiResponse<AdminDtos.UserView> ban(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestBody @Valid AdminDtos.StatusRequest r) { return ApiResponse.success(userService.changeStatus(p, id, User.Status.BANNED, r)); }
    @GetMapping("/users/{id}/roles") @PreAuthorize(GENERAL) public ApiResponse<Map<String, String>> roles(@PathVariable Long id) { return ApiResponse.success(userService.roles(id)); }
    @PutMapping("/users/{id}/roles") @PreAuthorize("hasRole('SUPER_ADMIN')") public ApiResponse<AdminDtos.UserView> role(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestBody @Valid AdminDtos.RoleRequest r) { return ApiResponse.success(userService.changeRole(p, id, r.role())); }
    @PutMapping("/users/{id}/role") @PreAuthorize("hasRole('SUPER_ADMIN')") public ApiResponse<AdminDtos.UserView> updateRole(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestBody @Valid AdminDtos.RoleRequest r) { return ApiResponse.success(userService.changeRole(p, id, r.role())); }
    @GetMapping("/roles") @PreAuthorize(GENERAL) public ApiResponse<List<AdminDtos.RoleView>> listRoles() { return ApiResponse.success(platform.roles()); }

    @GetMapping("/communities") @PreAuthorize(MODERATION) public ApiResponse<Page<AdminDtos.CommunityView>> communities(@RequestParam(required = false) String search, @RequestParam(required = false) String status, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return ApiResponse.success(platform.communities(search, status, page, size)); }
    @GetMapping("/communities/{id}") @PreAuthorize(MODERATION) public ApiResponse<AdminDtos.CommunityView> community(@PathVariable Long id) { return ApiResponse.success(platform.community(id)); }
    @PostMapping("/communities/{id}/suspend") @PreAuthorize(MODERATION) public ApiResponse<AdminDtos.CommunityView> suspendCommunity(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestBody(required = false) @Valid AdminDtos.ModerationRequest r) { return ApiResponse.success(platform.communityStatus(p, id, Community.Status.SUSPENDED, r == null ? null : r.reason())); }
    @PostMapping("/communities/{id}/restore") @PreAuthorize(MODERATION) public ApiResponse<AdminDtos.CommunityView> restoreCommunity(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) { return ApiResponse.success(platform.communityStatus(p, id, Community.Status.ACTIVE, null)); }

    @GetMapping("/posts") @PreAuthorize(MODERATION) public ApiResponse<Page<AdminDtos.PostView>> posts(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return ApiResponse.success(platform.posts(page, size)); }
    @GetMapping("/posts/{id}") @PreAuthorize(MODERATION) public ApiResponse<AdminDtos.PostView> post(@PathVariable Long id) { return ApiResponse.success(platform.post(id)); }
    @PostMapping("/posts/{id}/hide") @PreAuthorize(MODERATION) public ApiResponse<AdminDtos.PostView> hidePost(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestBody(required = false) @Valid AdminDtos.ModerationRequest r) { return ApiResponse.success(platform.hidePost(p, id, r == null ? null : r.reason())); }
    @PostMapping("/posts/{id}/restore") @PreAuthorize(MODERATION) public ApiResponse<AdminDtos.PostView> restorePost(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) { return ApiResponse.success(platform.restorePost(p, id)); }
    @DeleteMapping("/posts/{id}") @PreAuthorize(MODERATION) public ApiResponse<Void> removePost(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestBody(required = false) AdminDtos.ModerationRequest r) { platform.removePost(p, id, r == null ? null : r.reason()); return ApiResponse.successMessage("Post removed"); }

    @GetMapping("/comments") @PreAuthorize(MODERATION) public ApiResponse<Page<AdminDtos.CommentView>> comments(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return ApiResponse.success(platform.comments(page, size)); }
    @GetMapping("/comments/{id}") @PreAuthorize(MODERATION) public ApiResponse<AdminDtos.CommentView> comment(@PathVariable Long id) { return ApiResponse.success(platform.comment(id)); }
    @PostMapping("/comments/{id}/hide") @PreAuthorize(MODERATION) public ApiResponse<AdminDtos.CommentView> hideComment(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestBody(required = false) @Valid AdminDtos.ModerationRequest r) { return ApiResponse.success(platform.hideComment(p, id, r == null ? null : r.reason())); }
    @PostMapping("/comments/{id}/restore") @PreAuthorize(MODERATION) public ApiResponse<AdminDtos.CommentView> restoreComment(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) { return ApiResponse.success(platform.restoreComment(p, id)); }
    @DeleteMapping("/comments/{id}") @PreAuthorize(MODERATION) public ApiResponse<Void> removeComment(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestBody(required = false) AdminDtos.ModerationRequest r) { platform.removeComment(p, id, r == null ? null : r.reason()); return ApiResponse.successMessage("Comment removed"); }

    @GetMapping("/reports") @PreAuthorize(MODERATION) public ApiResponse<Page<AdminDtos.ReportView>> reports(
            @RequestParam(required = false) String status, @RequestParam(required = false) String targetType,
            @RequestParam(required = false) String reason, @RequestParam(required = false) Long reporterId,
            @RequestParam(required = false) Long assignedModeratorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return ApiResponse.success(platform.reports(status, targetType, reason, reporterId, assignedModeratorId, from, to, page, size)); }
    @GetMapping("/reports/{id}") @PreAuthorize(MODERATION) public ApiResponse<AdminDtos.ReportView> report(@PathVariable Long id) { return ApiResponse.success(platform.report(id)); }
    @PostMapping("/reports/{id}/review") @PreAuthorize(MODERATION) public ApiResponse<AdminDtos.ReportView> review(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) { return ApiResponse.success(platform.reviewReport(p, id)); }
    @PostMapping("/reports/{id}/resolve") @PreAuthorize(MODERATION) public ApiResponse<AdminDtos.ReportView> resolve(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestBody @Valid AdminDtos.ResolveReportRequest r) { return ApiResponse.success(platform.resolveReport(p, id, r)); }
    @PostMapping("/reports/{id}/assign") @PreAuthorize(GENERAL) public ApiResponse<AdminDtos.ReportView> assign(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestBody @Valid AdminDtos.AssignReportRequest r) { return ApiResponse.success(platform.assignReport(p, id, r.moderatorId())); }

    @GetMapping("/announcements") @PreAuthorize(GENERAL) public ApiResponse<Page<AdminDtos.AnnouncementView>> announcements(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return ApiResponse.success(platform.announcements(page, size)); }
    @PostMapping("/announcements") @PreAuthorize(GENERAL) public ApiResponse<AdminDtos.AnnouncementView> createAnnouncement(@AuthenticationPrincipal UserPrincipal p, @RequestBody @Valid AdminDtos.AnnouncementRequest r) { return ApiResponse.success(platform.createAnnouncement(p, r)); }
    @PutMapping("/announcements/{id}") @PreAuthorize(GENERAL) public ApiResponse<AdminDtos.AnnouncementView> updateAnnouncement(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestBody @Valid AdminDtos.AnnouncementRequest r) { return ApiResponse.success(platform.updateAnnouncement(p, id, r)); }
    @PostMapping("/announcements/{id}/publish") @PreAuthorize(GENERAL) public ApiResponse<AdminDtos.AnnouncementView> publishAnnouncement(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) { return ApiResponse.success(platform.publishAnnouncement(p, id)); }
    @PostMapping("/announcements/{id}/archive") @PreAuthorize(GENERAL) public ApiResponse<AdminDtos.AnnouncementView> archiveAnnouncement(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) { return ApiResponse.success(platform.archiveAnnouncement(p, id)); }

    @GetMapping("/opportunities") @PreAuthorize(PLACEMENT) public ApiResponse<Page<AdminDtos.OpportunityView>> opportunities(@RequestParam(required = false) String status, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return ApiResponse.success(platform.opportunities(status, page, size)); }
    @GetMapping("/opportunities/{id}") @PreAuthorize(PLACEMENT) public ApiResponse<AdminDtos.OpportunityView> opportunity(@PathVariable Long id) { return ApiResponse.success(platform.opportunity(id)); }
    @PostMapping("/opportunities") @PreAuthorize(PLACEMENT) public ApiResponse<AdminDtos.OpportunityView> createOpportunity(@AuthenticationPrincipal UserPrincipal p, @RequestBody @Valid AdminDtos.OpportunityRequest r) { return ApiResponse.success(platform.createOpportunity(p, r)); }
    @PutMapping("/opportunities/{id}") @PreAuthorize(PLACEMENT) public ApiResponse<AdminDtos.OpportunityView> updateOpportunity(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id, @RequestBody @Valid AdminDtos.OpportunityRequest r) { return ApiResponse.success(platform.updateOpportunity(p, id, r)); }
    @PostMapping("/opportunities/{id}/publish") @PreAuthorize(PLACEMENT) public ApiResponse<AdminDtos.OpportunityView> publishOpportunity(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) { return ApiResponse.success(platform.opportunityStatus(p, id, Opportunity.Status.ACTIVE)); }
    @PostMapping("/opportunities/{id}/close") @PreAuthorize(PLACEMENT) public ApiResponse<AdminDtos.OpportunityView> closeOpportunity(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) { return ApiResponse.success(platform.opportunityStatus(p, id, Opportunity.Status.CLOSED)); }
    @PostMapping("/opportunities/{id}/archive") @PreAuthorize(PLACEMENT) public ApiResponse<AdminDtos.OpportunityView> archiveOpportunity(@AuthenticationPrincipal UserPrincipal p, @PathVariable Long id) { return ApiResponse.success(platform.opportunityStatus(p, id, Opportunity.Status.ARCHIVED)); }
    @GetMapping("/opportunities/{id}/applications") @PreAuthorize(PLACEMENT)
    public ApiResponse<Page<com.studentos.opportunity.dto.OpportunityAdminApplicationDTO>> opportunityApplications(
            @PathVariable Long id, @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(opportunityApplicationService.listOpportunityApplicationsForAdmin(id, status, page, size));
    }

    @PutMapping("/applications/{id}/status") @PreAuthorize(PLACEMENT)
    public ApiResponse<com.studentos.opportunity.dto.OpportunityApplicationDTO> updateApplicationStatus(
            @AuthenticationPrincipal UserPrincipal p, @PathVariable Long id,
            @RequestBody @Valid com.studentos.opportunity.OpportunityApplicationService.StatusUpdateRequest r) {
        return ApiResponse.success(opportunityApplicationService.updateStatusByAdmin(p, id, r.status(), r.notes()));
    }

    @GetMapping("/opportunities/analytics") @PreAuthorize(PLACEMENT)
    public ApiResponse<com.studentos.opportunity.dto.OpportunityAnalyticsDTO> opportunityAnalytics() {
        return ApiResponse.success(opportunityApplicationService.getAnalytics());
    }

    @PostMapping("/notifications") @PreAuthorize(GENERAL)
    public ApiResponse<Void> broadcastNotification(@AuthenticationPrincipal UserPrincipal p,
                                                   @RequestBody @Valid AdminDtos.AdminNotificationRequest r) {
        platform.broadcastNotification(p, r);
        return ApiResponse.successMessage("Broadcast notification sent successfully");
    }

    @GetMapping("/analytics/overview") @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PLACEMENT_ADMIN')")
    public ApiResponse<AdminDtos.AnalyticsView> analyticsOverview() { return ApiResponse.success(platform.analytics("overview")); }

    @GetMapping("/analytics/users") @PreAuthorize(GENERAL)
    public ApiResponse<AdminDtos.AnalyticsView> analyticsUsers() { return ApiResponse.success(platform.analytics("users")); }

    @GetMapping("/analytics/opportunities") @PreAuthorize(PLACEMENT)
    public ApiResponse<AdminDtos.AnalyticsView> analyticsOpportunities() { return ApiResponse.success(platform.analytics("opportunities")); }

    @GetMapping("/analytics/applications") @PreAuthorize(PLACEMENT)
    public ApiResponse<AdminDtos.AnalyticsView> analyticsApplications() { return ApiResponse.success(platform.analytics("applications")); }

    @GetMapping("/analytics/community") @PreAuthorize(MODERATION)
    public ApiResponse<AdminDtos.AnalyticsView> analyticsCommunity() { return ApiResponse.success(platform.analytics("community")); }

    @GetMapping("/analytics/ai") @PreAuthorize(GENERAL)
    public ApiResponse<AdminDtos.AIAnalyticsView> analyticsAI() { return ApiResponse.success(platform.aiAnalytics()); }

    @GetMapping("/analytics/{area}") @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PLACEMENT_ADMIN')") public ApiResponse<AdminDtos.AnalyticsView> analytics(@PathVariable String area) { return ApiResponse.success(platform.analytics(area)); }
    @GetMapping("/audit-logs") @PreAuthorize(GENERAL) public ApiResponse<Page<AdminDtos.AuditView>> audit(
            @RequestParam(required = false) String search, @RequestParam(required = false) String action,
            @RequestParam(required = false) Long actorId, @RequestParam(required = false) String targetType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "desc") String direction) { return ApiResponse.success(audit.list(search, action, actorId, targetType, from, to, page, size, direction)); }
    @GetMapping("/system/health") @PreAuthorize("isAuthenticated()") public ApiResponse<AdminDtos.HealthView> health() { return ApiResponse.success(platform.health()); }
    @GetMapping("/settings") @PreAuthorize("hasRole('SUPER_ADMIN')") public ApiResponse<List<AdminDtos.SettingView>> settings() { return ApiResponse.success(platform.settings()); }
    @PutMapping("/settings/{key}") @PreAuthorize("hasRole('SUPER_ADMIN')") public ApiResponse<AdminDtos.SettingView> setting(@AuthenticationPrincipal UserPrincipal p, @PathVariable String key, @RequestBody @Valid AdminDtos.SettingRequest r) { return ApiResponse.success(platform.setting(p, key, r)); }
}
