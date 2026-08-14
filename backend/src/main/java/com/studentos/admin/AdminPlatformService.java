package com.studentos.admin;

import com.studentos.auth.*;
import com.studentos.common.ApiException;
import com.studentos.community.entity.*;
import com.studentos.community.repository.*;
import com.studentos.opportunity.entity.*;
import com.studentos.opportunity.repository.*;
import com.studentos.security.UserPrincipal;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AdminPlatformService {
    private final UserRepository users;
    private final CommunityRepository communities;
    private final CommunityMemberRepository members;
    private final CommunityPostRepository posts;
    private final PostCommentRepository comments;
    private final ReportRepository reports;
    private final OpportunityRepository opportunities;
    private final OpportunityApplicationRepository opportunityApplications;
    private final AnnouncementRepository announcements;
    private final ModerationActionRepository moderationActions;
    private final SystemSettingRepository settings;
    private final AuditLogRepository auditLogs;
    private final AuditLogService audit;
    private final AdminRateLimiter rateLimiter;
    private final JdbcTemplate jdbc;

    public AdminPlatformService(UserRepository users, CommunityRepository communities,
                                CommunityMemberRepository members, CommunityPostRepository posts,
                                PostCommentRepository comments, ReportRepository reports,
                                OpportunityRepository opportunities, OpportunityApplicationRepository opportunityApplications,
                                AnnouncementRepository announcements, ModerationActionRepository moderationActions,
                                SystemSettingRepository settings, AuditLogRepository auditLogs,
                                AuditLogService audit, AdminRateLimiter rateLimiter, JdbcTemplate jdbc) {
        this.users = users; this.communities = communities; this.members = members; this.posts = posts;
        this.comments = comments; this.reports = reports; this.opportunities = opportunities;
        this.opportunityApplications = opportunityApplications; this.announcements = announcements;
        this.moderationActions = moderationActions; this.settings = settings; this.auditLogs = auditLogs;
        this.audit = audit; this.rateLimiter = rateLimiter; this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public AdminDtos.Dashboard dashboard() {
        List<AdminDtos.AuditView> recent = auditLogs.findAll(PageRequest.of(0, 8, Sort.by("createdAt").descending()))
                .stream().map(AuditLogService::view).toList();
        return new AdminDtos.Dashboard(
                count("SELECT COUNT(*) FROM users"), count("SELECT COUNT(*) FROM users WHERE active=1 AND account_status='ACTIVE'"),
                count("SELECT COUNT(*) FROM users WHERE account_status='SUSPENDED'"), count("SELECT COUNT(*) FROM users WHERE role='STUDENT'"),
                count("SELECT COUNT(*) FROM student_profiles WHERE graduation_year < YEAR(CURDATE())"),
                count("SELECT COUNT(*) FROM mentorship_profiles WHERE active=1"), count("SELECT COUNT(*) FROM communities"),
                count("SELECT COUNT(*) FROM community_posts WHERE deleted_at IS NULL"), count("SELECT COUNT(*) FROM reports"),
                count("SELECT COUNT(*) FROM reports WHERE status IN ('OPEN','UNDER_REVIEW','ESCALATED')"),
                count("SELECT COUNT(*) FROM opportunities"), count("SELECT COUNT(*) FROM opportunities WHERE status='ACTIVE'"),
                count("SELECT (SELECT COUNT(*) FROM opportunity_applications)+(SELECT COUNT(*) FROM placement_applications)"),
                count("SELECT COUNT(DISTINCT user_id) FROM placement_applications WHERE status IN ('SELECTED','OFFERED')"),
                count("SELECT COUNT(*) FROM reports WHERE status IN ('OPEN','ESCALATED')"), recent);
    }

    @Transactional(readOnly = true)
    public Page<AdminDtos.CommunityView> communities(String search, String status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), cap(size), Sort.by("createdAt").descending());
        return communities.findAll((root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> p = new ArrayList<>();
            if (search != null && !search.isBlank()) p.add(cb.like(cb.lower(root.get("name")), "%" + search.toLowerCase(Locale.ROOT) + "%"));
            if (status != null && !status.isBlank()) p.add(cb.equal(root.get("status"), enumValue(Community.Status.class, status, "community status")));
            return cb.and(p.toArray(jakarta.persistence.criteria.Predicate[]::new));
        }, pageable).map(this::communityView);
    }

    @Transactional(readOnly = true)
    public AdminDtos.CommunityView community(Long id) { return communityView(requireCommunity(id)); }

    @Transactional
    public AdminDtos.CommunityView communityStatus(UserPrincipal actor, Long id, Community.Status status, String reason) {
        rateLimiter.check(actor.id());
        Community community = requireCommunity(id);
        community.setStatus(status);
        communities.save(community);
        audit.record(actor, "COMMUNITY_" + status.name(), "COMMUNITY", id, clean(reason, 1000, "Changed community status"));
        return communityView(community);
    }

    @Transactional(readOnly = true)
    public Page<AdminDtos.PostView> posts(int page, int size) {
        return posts.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), cap(size))).map(this::postView);
    }
    @Transactional(readOnly = true) public AdminDtos.PostView post(Long id) { return postView(requirePost(id)); }
    @Transactional public AdminDtos.PostView hidePost(UserPrincipal actor, Long id, String reason) { CommunityPost p = requirePost(id); p.setDeletedAt(LocalDateTime.now()); posts.save(p); moderate(actor, null, "POST", id, "POST_HIDDEN", reason, null); return postView(p); }
    @Transactional public AdminDtos.PostView restorePost(UserPrincipal actor, Long id) { CommunityPost p = requirePost(id); p.setDeletedAt(null); posts.save(p); moderate(actor, null, "POST", id, "POST_RESTORED", null, null); return postView(p); }
    @Transactional public void removePost(UserPrincipal actor, Long id, String reason) { CommunityPost p = requirePost(id); p.setDeletedAt(LocalDateTime.now()); posts.save(p); moderate(actor, null, "POST", id, "POST_DELETED", reason, null); }

    @Transactional(readOnly = true)
    public Page<AdminDtos.CommentView> comments(int page, int size) {
        return comments.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), cap(size))).map(this::commentView);
    }
    @Transactional(readOnly = true) public AdminDtos.CommentView comment(Long id) { return commentView(requireComment(id)); }
    @Transactional public AdminDtos.CommentView hideComment(UserPrincipal actor, Long id, String reason) { PostComment c = requireComment(id); c.setDeletedAt(LocalDateTime.now()); comments.save(c); moderate(actor, null, "COMMENT", id, "COMMENT_HIDDEN", reason, null); return commentView(c); }
    @Transactional public AdminDtos.CommentView restoreComment(UserPrincipal actor, Long id) { PostComment c = requireComment(id); c.setDeletedAt(null); comments.save(c); moderate(actor, null, "COMMENT", id, "COMMENT_RESTORED", null, null); return commentView(c); }
    @Transactional public void removeComment(UserPrincipal actor, Long id, String reason) { PostComment c = requireComment(id); c.setDeletedAt(LocalDateTime.now()); comments.save(c); moderate(actor, null, "COMMENT", id, "COMMENT_DELETED", reason, null); }

    @Transactional(readOnly = true)
    public Page<AdminDtos.ReportView> reports(String status, String targetType, String reason, Long reporterId,
                                               Long assignedModeratorId, LocalDateTime from, LocalDateTime to,
                                               int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), cap(size), Sort.by("createdAt").descending());
        Page<Report> result = reports.findAll((root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            if (status != null && !status.isBlank()) predicates.add(cb.equal(root.get("status"), enumValue(Report.Status.class, status, "report status")));
            if (targetType != null && !targetType.isBlank()) predicates.add(cb.equal(root.get("targetType"), enumValue(Report.TargetType.class, targetType, "target type")));
            if (reason != null && !reason.isBlank()) predicates.add(cb.like(cb.lower(root.get("reason")), "%" + reason.toLowerCase(Locale.ROOT) + "%"));
            if (reporterId != null) predicates.add(cb.equal(root.get("reporterId"), reporterId));
            if (assignedModeratorId != null) predicates.add(cb.equal(root.get("assignedModeratorId"), assignedModeratorId));
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            if (to != null) predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        }, pageable);
        return result.map(this::reportView);
    }

    @Transactional(readOnly = true)
    public AdminDtos.ReportView report(Long id) { return reportView(requireReport(id)); }

    @Transactional
    public AdminDtos.ReportView reviewReport(UserPrincipal actor, Long id) {
        rateLimiter.check(actor.id());
        Report report = requireReport(id);
        if (report.getStatus() != Report.Status.OPEN && report.getStatus() != Report.Status.ESCALATED) throw conflict("Report is not available for review");
        report.setStatus(Report.Status.UNDER_REVIEW); report.setReviewedBy(actor.id()); report.setReviewedAt(LocalDateTime.now());
        reports.save(report); moderate(actor, report.getId(), report.getTargetType().name(), report.getTargetId(), "REPORT_REVIEWED", report.getReason(), null);
        return reportView(report);
    }

    @Transactional
    public AdminDtos.ReportView assignReport(UserPrincipal actor, Long id, Long moderatorId) {
        rateLimiter.check(actor.id());
        User moderator = users.findById(moderatorId).orElseThrow(() -> notFound("Moderator not found"));
        if (!Set.of(User.Role.MODERATOR, User.Role.CONTENT_MODERATOR, User.Role.ADMIN, User.Role.SUPER_ADMIN).contains(moderator.getRole())) throw bad("User is not an authorized moderator");
        Report report = requireReport(id); report.setAssignedModeratorId(moderatorId); reports.save(report);
        audit.record(actor, "REPORT_ASSIGNED", "REPORT", id, "Assigned report to moderator " + moderatorId);
        return reportView(report);
    }

    @Transactional
    public AdminDtos.ReportView resolveReport(UserPrincipal actor, Long id, AdminDtos.ResolveReportRequest request) {
        rateLimiter.check(actor.id());
        Report report = requireReport(id);
        if (Set.of(Report.Status.RESOLVED, Report.Status.REJECTED, Report.Status.DISMISSED).contains(report.getStatus())) throw conflict("Report has already been resolved");
        String action = request.action().trim().toUpperCase(Locale.ROOT);
        Set<String> allowed = Set.of("NO_ACTION", "WARNING", "CONTENT_HIDDEN", "CONTENT_REMOVED", "USER_SUSPENDED", "USER_BANNED", "COMMUNITY_SUSPENDED", "ESCALATED");
        if (!allowed.contains(action)) throw bad("Invalid resolution action");
        applyResolution(actor, report, action, request.notes());
        report.setStatus("ESCALATED".equals(action) ? Report.Status.ESCALATED : "NO_ACTION".equals(action) ? Report.Status.REJECTED : Report.Status.RESOLVED);
        report.setResolvedBy(actor.id()); report.setResolvedAt(LocalDateTime.now()); report.setResolutionAction(action); report.setResolutionNotes(clean(request.notes(), 2000, null));
        reports.save(report); moderate(actor, report.getId(), report.getTargetType().name(), report.getTargetId(), "REPORT_" + report.getStatus().name(), report.getReason(), request.notes());
        return reportView(report);
    }

    @Transactional(readOnly = true)
    public Page<AdminDtos.AnnouncementView> announcements(int page, int size) {
        return announcements.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), cap(size))).map(AdminPlatformService::announcementView);
    }
    @Transactional public AdminDtos.AnnouncementView createAnnouncement(UserPrincipal actor, AdminDtos.AnnouncementRequest request) { rateLimiter.check(actor.id()); Announcement a = new Announcement(); apply(a, request); a.setCreatedBy(actor.id()); announcements.save(a); audit.record(actor, "ANNOUNCEMENT_CREATED", "ANNOUNCEMENT", a.getId(), "Created announcement"); return announcementView(a); }
    @Transactional public AdminDtos.AnnouncementView updateAnnouncement(UserPrincipal actor, Long id, AdminDtos.AnnouncementRequest request) { rateLimiter.check(actor.id()); Announcement a = requireAnnouncement(id); if (a.getStatus() != Announcement.Status.DRAFT) throw conflict("Only draft announcements can be edited"); apply(a, request); announcements.save(a); audit.record(actor, "ANNOUNCEMENT_UPDATED", "ANNOUNCEMENT", id, "Updated announcement"); return announcementView(a); }
    @Transactional public AdminDtos.AnnouncementView publishAnnouncement(UserPrincipal actor, Long id) { rateLimiter.check(actor.id()); Announcement a = requireAnnouncement(id); if (a.getStatus() == Announcement.Status.ARCHIVED) throw conflict("Archived announcement cannot be published"); a.setStatus(Announcement.Status.PUBLISHED); a.setPublishedAt(LocalDateTime.now()); announcements.save(a); createAnnouncementNotifications(a); audit.record(actor, "ANNOUNCEMENT_PUBLISHED", "ANNOUNCEMENT", id, "Published announcement"); return announcementView(a); }
    @Transactional public AdminDtos.AnnouncementView archiveAnnouncement(UserPrincipal actor, Long id) { rateLimiter.check(actor.id()); Announcement a = requireAnnouncement(id); a.setStatus(Announcement.Status.ARCHIVED); announcements.save(a); audit.record(actor, "ANNOUNCEMENT_ARCHIVED", "ANNOUNCEMENT", id, "Archived announcement"); return announcementView(a); }

    @Transactional(readOnly = true)
    public Page<AdminDtos.OpportunityView> opportunities(String status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), cap(size), Sort.by("createdAt").descending());
        return opportunities.findAll((root, query, cb) -> status == null || status.isBlank() ? cb.conjunction()
                : cb.equal(root.get("status"), enumValue(Opportunity.Status.class, status, "opportunity status")), pageable).map(this::opportunityView);
    }
    @Transactional(readOnly = true) public AdminDtos.OpportunityView opportunity(Long id) { return opportunityView(requireOpportunity(id)); }
    @Transactional public AdminDtos.OpportunityView createOpportunity(UserPrincipal actor, AdminDtos.OpportunityRequest request) { rateLimiter.check(actor.id()); Opportunity o = new Opportunity(); apply(o, request); o.setSource(Opportunity.Source.ADMIN); o.setStatus(Opportunity.Status.DRAFT); opportunities.save(o); audit.record(actor, "OPPORTUNITY_CREATED", "OPPORTUNITY", o.getId(), "Created opportunity"); return opportunityView(o); }
    @Transactional public AdminDtos.OpportunityView updateOpportunity(UserPrincipal actor, Long id, AdminDtos.OpportunityRequest request) { rateLimiter.check(actor.id()); Opportunity o = requireOpportunity(id); if (o.getStatus() == Opportunity.Status.ARCHIVED) throw conflict("Archived opportunity cannot be edited"); apply(o, request); opportunities.save(o); audit.record(actor, "OPPORTUNITY_UPDATED", "OPPORTUNITY", id, "Updated opportunity"); return opportunityView(o); }
    @Transactional public AdminDtos.OpportunityView opportunityStatus(UserPrincipal actor, Long id, Opportunity.Status status) { rateLimiter.check(actor.id()); Opportunity o = requireOpportunity(id); if (status == Opportunity.Status.ACTIVE) { validatePublish(o); o.setPublishedAt(LocalDateTime.now()); } o.setStatus(status); opportunities.save(o); audit.record(actor, "OPPORTUNITY_" + (status == Opportunity.Status.ACTIVE ? "PUBLISHED" : status.name()), "OPPORTUNITY", id, "Changed opportunity status to " + status); return opportunityView(o); }

    @Transactional(readOnly = true) public List<AdminDtos.SettingView> settings() { return settings.findAll(Sort.by("key")).stream().map(AdminPlatformService::settingView).toList(); }
    @Transactional public AdminDtos.SettingView setting(UserPrincipal actor, String key, AdminDtos.SettingRequest request) { rateLimiter.check(actor.id()); if (!key.matches("[a-zA-Z0-9._-]{2,120}")) throw bad("Invalid setting key"); SystemSetting setting = settings.findById(key).orElseGet(SystemSetting::new); setting.setKey(key); setting.setValue(clean(request.value(), 2000, "")); setting.setDescription(clean(request.description(), 500, null)); setting.setUpdatedBy(actor.id()); settings.save(setting); audit.record(actor, "SETTINGS_CHANGED", "SETTING", null, "Updated setting " + key); return settingView(setting); }

    @Transactional(readOnly = true)
    public AdminDtos.HealthView health() {
        String database = "UP";
        try { jdbc.queryForObject("SELECT 1", Integer.class); } catch (DataAccessException ex) { database = "DOWN"; }
        return new AdminDtos.HealthView("UP", database, LocalDateTime.now());
    }

    @Transactional
    public void broadcastNotification(UserPrincipal actor, AdminDtos.AdminNotificationRequest request) {
        rateLimiter.check(actor.id());
        String aud = request.audience().trim().toUpperCase(Locale.ROOT);
        String title = clean(request.title(), 180, "Platform Notification");
        String message = clean(request.message(), 5000, "");

        if (aud.equals("SPECIFIC_USERS")) {
            if (request.userIds() == null || request.userIds().isEmpty()) {
                throw bad("User IDs list cannot be empty for SPECIFIC_USERS audience");
            }
            for (Long uid : request.userIds()) {
                jdbc.update("INSERT INTO placement_notifications(user_id,type,title,message,reference_id,is_read,created_at) VALUES(?, 'ADMIN_BROADCAST', ?, ?, ?, 0, NOW())",
                        uid, title, message, request.referenceId());
            }
        } else {
            String where = switch (aud) {
                case "STUDENTS" -> "u.role='STUDENT'";
                case "ADMINS" -> "u.role IN ('ADMIN','SUPER_ADMIN','MODERATOR','PLACEMENT_ADMIN','CONTENT_MODERATOR')";
                case "TEACHERS" -> "u.role='TEACHER'";
                case "MODERATORS" -> "u.role IN ('MODERATOR','CONTENT_MODERATOR')";
                case "PLACEMENT_ADMINS" -> "u.role='PLACEMENT_ADMIN'";
                case "ALL_USERS" -> "1=1";
                default -> "u.role = '" + aud + "'";
            };
            jdbc.update("INSERT INTO placement_notifications(user_id,type,title,message,reference_id,is_read,created_at) SELECT u.id,'ADMIN_BROADCAST',?,?,?,0,NOW() FROM users u WHERE u.active=1 AND u.account_status='ACTIVE' AND " + where,
                    title, message, request.referenceId());
        }

        audit.record(actor, "ADMIN_NOTIFICATION_SENT", "NOTIFICATION", request.referenceId(), "Sent broadcast notification to " + aud + ": " + title);
    }

    @Transactional(readOnly = true)
    public List<AdminDtos.RoleView> roles() {
        return Arrays.stream(User.Role.values()).map(r -> {
            String desc = switch (r) {
                case SUPER_ADMIN -> "Full platform superuser privileges and settings control";
                case ADMIN -> "Administrative management of users, content, reports, announcements";
                case MODERATOR -> "Community content moderation and report reviews";
                case PLACEMENT_ADMIN -> "Campus placements, drives, companies, and opportunity management";
                case CONTENT_MODERATOR -> "News, editorial, and discussion content moderation";
                case TEACHER -> "Classroom curriculum and learning management";
                case STUDENT -> "Student user with career, learning, and community access";
            };
            long count = count("SELECT COUNT(*) FROM users WHERE role=? AND active=1", r.name());
            return new AdminDtos.RoleView(r.name(), desc, count);
        }).toList();
    }

    @Transactional(readOnly = true)
    public AdminDtos.AIAnalyticsView aiAnalytics() {
        long total = count("SELECT COUNT(*) FROM ai_messages WHERE role='ASSISTANT'");
        long today = count("SELECT COUNT(*) FROM ai_messages WHERE role='ASSISTANT' AND created_at >= CURDATE()");
        long thumbsUp = count("SELECT COUNT(*) FROM ai_feedback WHERE rating='THUMBS_UP'");
        long thumbsDown = count("SELECT COUNT(*) FROM ai_feedback WHERE rating='THUMBS_DOWN'");

        Map<String, Long> byIntent = new LinkedHashMap<>();
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT context_type, COUNT(*) cnt FROM ai_conversations GROUP BY context_type");
        for (Map<String, Object> r : rows) {
            String type = (String) r.get("context_type");
            Long cnt = ((Number) r.get("cnt")).longValue();
            byIntent.put(type != null ? type : "GENERAL", cnt);
        }

        double avgTokens = 0.0;
        try {
            Double val = jdbc.queryForObject("SELECT AVG(tokens_used) FROM ai_usage WHERE usage_date >= NOW()-INTERVAL 7 DAY", Double.class);
            avgTokens = val != null ? val : 0.0;
        } catch (Exception ignored) {}

        return new AdminDtos.AIAnalyticsView(total, today, thumbsUp, thumbsDown, byIntent, avgTokens);
    }

    @Transactional(readOnly = true)
    public AdminDtos.AnalyticsView analytics(String area) {
        String key = area == null ? "overview" : area.toLowerCase(Locale.ROOT);
        Map<String, Object> totals = new LinkedHashMap<>();
        List<Map<String, Object>> series = List.of();
        switch (key) {
            case "overview" -> {
                totals.put("students", count("SELECT COUNT(*) FROM users WHERE role='STUDENT'"));
                totals.put("activeUsers", count("SELECT COUNT(*) FROM users WHERE account_status='ACTIVE'"));
                totals.put("opportunities", count("SELECT COUNT(*) FROM opportunities WHERE status='ACTIVE'"));
                totals.put("applications", count("SELECT (SELECT COUNT(*) FROM opportunity_applications)+(SELECT COUNT(*) FROM placement_applications)"));
                totals.put("communities", count("SELECT COUNT(*) FROM communities WHERE status='ACTIVE'"));
                totals.put("reportsPending", count("SELECT COUNT(*) FROM reports WHERE status IN ('OPEN','UNDER_REVIEW','ESCALATED')"));
                totals.put("aiRequests", count("SELECT COUNT(*) FROM ai_messages WHERE role='ASSISTANT'"));
            }
            case "users" -> {
                totals.put("total", count("SELECT COUNT(*) FROM users"));
                totals.put("active", count("SELECT COUNT(*) FROM users WHERE account_status='ACTIVE'"));
                totals.put("inactive", count("SELECT COUNT(*) FROM users WHERE account_status IN ('INACTIVE','DEACTIVATED')"));
                totals.put("suspended", count("SELECT COUNT(*) FROM users WHERE account_status='SUSPENDED'"));
                totals.put("students", count("SELECT COUNT(*) FROM users WHERE role='STUDENT'"));
                totals.put("admins", count("SELECT COUNT(*) FROM users WHERE role IN ('ADMIN','SUPER_ADMIN')"));
                series = jdbc.queryForList("SELECT role label, COUNT(*) value FROM users GROUP BY role");
            }
            case "user-growth" -> {
                totals.put("newLast30Days", count("SELECT COUNT(*) FROM users WHERE created_at >= NOW()-INTERVAL 30 DAY"));
                series = jdbc.queryForList("SELECT DATE_FORMAT(created_at, '%Y-%m') label, COUNT(*) value FROM users WHERE created_at >= NOW()-INTERVAL 12 MONTH GROUP BY label ORDER BY label");
            }
            case "communities", "community" -> {
                totals.put("communities", count("SELECT COUNT(*) FROM communities"));
                totals.put("members", count("SELECT COUNT(*) FROM community_members WHERE status='ACTIVE'"));
                totals.put("posts", count("SELECT COUNT(*) FROM community_posts WHERE deleted_at IS NULL"));
                totals.put("comments", count("SELECT COUNT(*) FROM post_comments WHERE deleted_at IS NULL"));
                totals.put("questions", count("SELECT COUNT(*) FROM community_posts WHERE post_type='QUESTION' AND deleted_at IS NULL"));
                totals.put("reports", count("SELECT COUNT(*) FROM reports"));
            }
            case "alumni" -> {
                totals.put("alumni", count("SELECT COUNT(*) FROM student_profiles WHERE graduation_year < YEAR(CURDATE())"));
                totals.put("mentors", count("SELECT COUNT(*) FROM mentorship_profiles WHERE active=1"));
            }
            case "opportunities" -> {
                totals.put("total", count("SELECT COUNT(*) FROM opportunities"));
                totals.put("active", count("SELECT COUNT(*) FROM opportunities WHERE status='ACTIVE'"));
                totals.put("draft", count("SELECT COUNT(*) FROM opportunities WHERE status='DRAFT'"));
                totals.put("closed", count("SELECT COUNT(*) FROM opportunities WHERE status IN ('CLOSED','EXPIRED','ARCHIVED')"));
                totals.put("applications", count("SELECT COUNT(*) FROM opportunity_applications"));
                series = jdbc.queryForList("SELECT status label, COUNT(*) value FROM opportunity_applications GROUP BY status");
            }
            case "applications" -> {
                totals.put("totalApplications", count("SELECT COUNT(*) FROM opportunity_applications"));
                totals.put("applied", count("SELECT COUNT(*) FROM opportunity_applications WHERE status='APPLIED'"));
                totals.put("shortlisted", count("SELECT COUNT(*) FROM opportunity_applications WHERE status='SHORTLISTED'"));
                totals.put("interview", count("SELECT COUNT(*) FROM opportunity_applications WHERE status='INTERVIEW'"));
                totals.put("offered", count("SELECT COUNT(*) FROM opportunity_applications WHERE status='OFFERED'"));
                totals.put("rejected", count("SELECT COUNT(*) FROM opportunity_applications WHERE status='REJECTED'"));
                series = jdbc.queryForList("SELECT status label, COUNT(*) value FROM opportunity_applications GROUP BY status");
            }
            case "placements" -> {
                totals.put("applications", count("SELECT COUNT(*) FROM placement_applications"));
                totals.put("selected", count("SELECT COUNT(*) FROM placement_applications WHERE status IN ('SELECTED','OFFERED')"));
                totals.put("placed", count("SELECT COUNT(DISTINCT user_id) FROM placement_applications WHERE status IN ('SELECTED','OFFERED')"));
                totals.put("averagePackage", decimal("SELECT COALESCE(AVG(salary),0) FROM placement_offers WHERE status IN ('RECEIVED','ACCEPTED')"));
                totals.put("highestPackage", decimal("SELECT COALESCE(MAX(salary),0) FROM placement_offers WHERE status IN ('RECEIVED','ACCEPTED')"));
                series = jdbc.queryForList("SELECT status label, COUNT(*) value FROM placement_applications GROUP BY status");
            }
            case "reports" -> {
                totals.put("total", count("SELECT COUNT(*) FROM reports"));
                totals.put("pending", count("SELECT COUNT(*) FROM reports WHERE status IN ('OPEN','UNDER_REVIEW','ESCALATED')"));
                totals.put("resolved", count("SELECT COUNT(*) FROM reports WHERE status IN ('RESOLVED','REJECTED','DISMISSED')"));
                series = jdbc.queryForList("SELECT status label, COUNT(*) value FROM reports GROUP BY status");
            }
            case "ai" -> {
                totals.put("totalRequests", count("SELECT COUNT(*) FROM ai_messages WHERE role='ASSISTANT'"));
                totals.put("requestsToday", count("SELECT COUNT(*) FROM ai_messages WHERE role='ASSISTANT' AND created_at >= CURDATE()"));
                totals.put("conversations", count("SELECT COUNT(*) FROM ai_conversations"));
                totals.put("thumbsUp", count("SELECT COUNT(*) FROM ai_feedback WHERE rating='THUMBS_UP'"));
                totals.put("thumbsDown", count("SELECT COUNT(*) FROM ai_feedback WHERE rating='THUMBS_DOWN'"));
                series = jdbc.queryForList("SELECT context_type label, COUNT(*) value FROM ai_conversations GROUP BY context_type");
            }
            default -> {
                totals.put("posts", count("SELECT COUNT(*) FROM community_posts"));
                totals.put("comments", count("SELECT COUNT(*) FROM post_comments"));
                totals.put("likes", count("SELECT COUNT(*) FROM post_likes"));
                totals.put("messages", count("SELECT COUNT(*) FROM messages"));
                totals.put("applications", count("SELECT (SELECT COUNT(*) FROM opportunity_applications)+(SELECT COUNT(*) FROM placement_applications)"));
            }
        }
        return new AdminDtos.AnalyticsView(totals, series);
    }

    private void applyResolution(UserPrincipal actor, Report report, String action, String notes) {
        switch (action) {
            case "CONTENT_HIDDEN", "CONTENT_REMOVED" -> {
                if (report.getTargetType() == Report.TargetType.POST) { CommunityPost post = requirePost(report.getTargetId()); post.setDeletedAt(LocalDateTime.now()); posts.save(post); }
                else if (report.getTargetType() == Report.TargetType.COMMENT) { PostComment comment = requireComment(report.getTargetId()); comment.setDeletedAt(LocalDateTime.now()); comments.save(comment); }
                else throw bad("Content action requires a post or comment report");
            }
            case "USER_SUSPENDED", "USER_BANNED" -> {
                Long userId = report.getTargetType() == Report.TargetType.USER ? report.getTargetId() : contentOwner(report);
                User user = users.findById(userId).orElseThrow(() -> notFound("Reported user not found"));
                if (Set.of(User.Role.ADMIN, User.Role.SUPER_ADMIN).contains(user.getRole())) throw new ApiException(HttpStatus.FORBIDDEN, "Administrative accounts require dedicated user management review");
                user.setStatus("USER_BANNED".equals(action) ? User.Status.BANNED : User.Status.SUSPENDED); user.setActive(false); user.setStatusReason(clean(notes, 1000, report.getReason())); user.setStatusChangedBy(actor.id()); user.setStatusChangedAt(LocalDateTime.now()); users.save(user);
            }
            case "COMMUNITY_SUSPENDED" -> {
                if (report.getTargetType() != Report.TargetType.POST) throw bad("Community suspension requires a community post report");
                CommunityPost post = requirePost(report.getTargetId()); if (post.getCommunityId() == null) throw bad("Reported post is not in a community");
                Community community = requireCommunity(post.getCommunityId()); community.setStatus(Community.Status.SUSPENDED); communities.save(community);
            }
            default -> { }
        }
    }

    private Long contentOwner(Report report) { return report.getTargetType() == Report.TargetType.POST ? requirePost(report.getTargetId()).getUserId() : requireComment(report.getTargetId()).getUserId(); }
    private void moderate(UserPrincipal actor, Long reportId, String targetType, Long targetId, String action, String reason, String notes) { rateLimiter.check(actor.id()); ModerationAction m = new ModerationAction(); m.setReportId(reportId); m.setAdminId(actor.id()); m.setTargetType(targetType); m.setTargetId(targetId); m.setAction(action); m.setReason(clean(reason, 1000, null)); m.setNotes(clean(notes, 2000, null)); moderationActions.save(m); audit.record(actor, action, targetType, targetId, action.replace('_', ' ')); }
    private void apply(Announcement a, AdminDtos.AnnouncementRequest r) { a.setTitle(clean(r.title(), 180, "")); a.setContent(clean(r.content(), 10000, "")); a.setType(enumValue(Announcement.Type.class, r.type(), "announcement type")); a.setTargetAudience(enumValue(Announcement.Audience.class, r.targetAudience(), "target audience")); if (a.getTargetAudience() == Announcement.Audience.SPECIFIC_COMMUNITY && r.communityId() == null) throw bad("A community is required for this audience"); if (r.communityId() != null) requireCommunity(r.communityId()); a.setCommunityId(r.communityId()); a.setExpiresAt(r.expiresAt()); }
    private void createAnnouncementNotifications(Announcement a) { String where = switch (a.getTargetAudience()) { case STUDENTS -> "u.role='STUDENT'"; case ADMINS -> "u.role IN ('ADMIN','SUPER_ADMIN','MODERATOR','PLACEMENT_ADMIN','CONTENT_MODERATOR')"; case ALUMNI -> "EXISTS (SELECT 1 FROM student_profiles sp WHERE sp.user_id=u.id AND sp.graduation_year<YEAR(CURDATE()))"; case MENTORS -> "EXISTS (SELECT 1 FROM mentorship_profiles mp WHERE mp.user_id=u.id AND mp.active=1)"; case SPECIFIC_COMMUNITY -> "EXISTS (SELECT 1 FROM community_members cm WHERE cm.user_id=u.id AND cm.community_id=" + a.getCommunityId() + " AND cm.status='ACTIVE')"; default -> "1=1"; }; jdbc.update("INSERT INTO placement_notifications(user_id,type,title,message,reference_id,is_read,created_at) SELECT u.id,'ADMIN_ANNOUNCEMENT',?,?,?,0,NOW() FROM users u WHERE u.active=1 AND u.account_status='ACTIVE' AND " + where, a.getTitle(), a.getContent(), a.getId()); }
    private void apply(Opportunity o, AdminDtos.OpportunityRequest r) { o.setTitle(clean(r.title(), 200, "")); o.setDescription(clean(r.description(), 10000, "")); o.setType(enumValue(Opportunity.Type.class, r.type(), "opportunity type")); o.setCompanyId(r.companyId()); o.setRole(clean(r.role(), 150, "")); o.setLocation(clean(r.location(), 150, "")); o.setRemote(r.remote()); o.setEmploymentType(optionalEnum(Opportunity.EmploymentType.class, r.employmentType())); o.setExperienceLevel(optionalEnum(Opportunity.ExperienceLevel.class, r.experienceLevel())); if (r.salaryMin() != null && r.salaryMax() != null && r.salaryMin().compareTo(r.salaryMax()) > 0) throw bad("Minimum salary cannot exceed maximum salary"); o.setSalaryMin(r.salaryMin()); o.setSalaryMax(r.salaryMax()); o.setCurrency(r.currency() == null || r.currency().isBlank() ? "INR" : r.currency().toUpperCase(Locale.ROOT)); o.setApplicationUrl(validateUrl(r.applicationUrl())); o.setApplicationDeadline(r.applicationDeadline()); }
    private void validatePublish(Opportunity o) { if (blank(o.getTitle()) || blank(o.getDescription()) || blank(o.getRole()) || blank(o.getLocation()) || o.getApplicationDeadline() == null || !o.getApplicationDeadline().isAfter(LocalDateTime.now())) throw bad("Opportunity is incomplete or its deadline has passed"); }
    private String validateUrl(String value) { if (value == null || value.isBlank()) return null; try { URI uri = URI.create(value.trim()); if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) throw bad("Application URL must be a valid HTTPS URL"); return uri.toString(); } catch (IllegalArgumentException ex) { throw bad("Application URL must be a valid HTTPS URL"); } }

    private AdminDtos.CommunityView communityView(Community c) { return new AdminDtos.CommunityView(c.getId(), c.getName(), c.getDescription(), c.getCategory().name(), userName(c.getCreatedBy()), c.getStatus().name(), members.countByCommunityIdAndStatus(c.getId(), CommunityMember.Status.ACTIVE), posts.countByCommunityId(c.getId()), count("SELECT COUNT(*) FROM reports r JOIN community_posts p ON r.target_type='POST' AND r.target_id=p.id WHERE p.community_id=?", c.getId()), c.getCreatedAt()); }
    private AdminDtos.PostView postView(CommunityPost p) { return new AdminDtos.PostView(p.getId(), p.getUserId(), userName(p.getUserId()), p.getContent(), p.getPostType().name(), p.getCommunityId(), p.getDeletedAt() != null, count("SELECT COUNT(*) FROM reports WHERE target_type='POST' AND target_id=?", p.getId()), p.getCreatedAt()); }
    private AdminDtos.CommentView commentView(PostComment c) { return new AdminDtos.CommentView(c.getId(), c.getPostId(), c.getUserId(), userName(c.getUserId()), c.getContent(), c.getDeletedAt() != null, count("SELECT COUNT(*) FROM reports WHERE target_type='COMMENT' AND target_id=?", c.getId()), c.getCreatedAt()); }
    private AdminDtos.ReportView reportView(Report r) { return new AdminDtos.ReportView(r.getId(), r.getReporterId(), userName(r.getReporterId()), r.getTargetType().name(), r.getTargetId(), r.getReason(), r.getStatus().name(), r.getAssignedModeratorId(), r.getCreatedAt(), r.getReviewedAt(), r.getResolvedAt(), r.getResolutionAction(), r.getResolutionNotes(), r.getVersion()); }
    private AdminDtos.OpportunityView opportunityView(Opportunity o) { return new AdminDtos.OpportunityView(o.getId(), o.getTitle(), o.getDescription(), o.getType().name(), o.getCompanyId(), o.getRole(), o.getLocation(), o.isRemote(), o.getStatus().name(), o.getApplicationDeadline(), o.getPublishedAt(), count("SELECT COUNT(*) FROM opportunity_applications WHERE opportunity_id=?", o.getId())); }
    private static AdminDtos.AnnouncementView announcementView(Announcement a) { return new AdminDtos.AnnouncementView(a.getId(), a.getTitle(), a.getContent(), a.getType().name(), a.getTargetAudience().name(), a.getCommunityId(), a.getCreatedBy(), a.getStatus().name(), a.getPublishedAt(), a.getExpiresAt(), a.getCreatedAt(), a.getUpdatedAt()); }
    private static AdminDtos.SettingView settingView(SystemSetting s) { return new AdminDtos.SettingView(s.getKey(), s.getValue(), s.getDescription(), s.getUpdatedBy(), s.getUpdatedAt()); }
    private String userName(Long id) { return users.findById(id).map(User::getName).orElse("Unknown user"); }
    private Community requireCommunity(Long id) { return communities.findById(id).orElseThrow(() -> notFound("Community not found")); }
    private CommunityPost requirePost(Long id) { return posts.findById(id).orElseThrow(() -> notFound("Post not found")); }
    private PostComment requireComment(Long id) { return comments.findById(id).orElseThrow(() -> notFound("Comment not found")); }
    private Report requireReport(Long id) { return reports.findById(id).orElseThrow(() -> notFound("Report not found")); }
    private Announcement requireAnnouncement(Long id) { return announcements.findById(id).orElseThrow(() -> notFound("Announcement not found")); }
    private Opportunity requireOpportunity(Long id) { return opportunities.findById(id).orElseThrow(() -> notFound("Opportunity not found")); }
    private long count(String sql, Object... args) { Long n = jdbc.queryForObject(sql, Long.class, args); return n == null ? 0 : n; }
    private Object decimal(String sql) { Object value = jdbc.queryForObject(sql, Object.class); return value == null ? 0 : value; }
    private static int cap(int size) { return Math.min(Math.max(size, 1), 100); }
    private static boolean blank(String value) { return value == null || value.isBlank(); }
    private static String clean(String value, int max, String fallback) { if (value == null || value.isBlank()) return fallback; String clean = value.replace("<", "&lt;").replace(">", "&gt;").trim(); return clean.length() > max ? clean.substring(0, max) : clean; }
    private static <E extends Enum<E>> E enumValue(Class<E> type, String value, String label) { try { return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT)); } catch (Exception ex) { throw bad("Invalid " + label); } }
    private static <E extends Enum<E>> E optionalEnum(Class<E> type, String value) { return value == null || value.isBlank() ? null : enumValue(type, value, "value"); }
    private static ApiException bad(String message) { return new ApiException(HttpStatus.BAD_REQUEST, message); }
    private static ApiException conflict(String message) { return new ApiException(HttpStatus.CONFLICT, message); }
    private static ApiException notFound(String message) { return new ApiException(HttpStatus.NOT_FOUND, message); }
}
