package com.studentos.admin;

import com.studentos.auth.UserRepository;
import com.studentos.community.repository.*;
import com.studentos.opportunity.repository.*;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminPlatformServiceTest {

    @Mock private UserRepository users;
    @Mock private CommunityRepository communities;
    @Mock private CommunityMemberRepository members;
    @Mock private CommunityPostRepository posts;
    @Mock private PostCommentRepository comments;
    @Mock private ReportRepository reports;
    @Mock private OpportunityRepository opportunities;
    @Mock private OpportunityApplicationRepository opportunityApplications;
    @Mock private AnnouncementRepository announcements;
    @Mock private ModerationActionRepository moderationActions;
    @Mock private SystemSettingRepository settings;
    @Mock private AuditLogRepository auditLogs;
    @Mock private AuditLogService audit;
    @Mock private AdminRateLimiter rateLimiter;
    @Mock private JdbcTemplate jdbc;

    private AdminPlatformService service;

    @BeforeEach
    void setUp() {
        service = new AdminPlatformService(
                users, communities, members, posts, comments, reports,
                opportunities, opportunityApplications, announcements, moderationActions,
                settings, auditLogs, audit, rateLimiter, jdbc
        );
    }

    @Test
    void testRolesList() {
        when(jdbc.queryForObject(anyString(), eq(Long.class), any(Object[].class))).thenReturn(5L);
        List<AdminDtos.RoleView> roles = service.roles();
        assertNotNull(roles);
        assertFalse(roles.isEmpty());
        assertTrue(roles.stream().anyMatch(r -> r.role().equals("SUPER_ADMIN")));
        assertTrue(roles.stream().anyMatch(r -> r.role().equals("STUDENT")));
    }

    @Test
    void testBroadcastNotificationToStudents() {
        UserPrincipal admin = new UserPrincipal(1L, "Admin User", "admin@test.com", "ROLE_ADMIN");
        AdminDtos.AdminNotificationRequest req = new AdminDtos.AdminNotificationRequest(
                "Important Drive", "Join the placement drive", "STUDENTS", 10L, "ANNOUNCEMENT", null
        );

        when(jdbc.update(anyString(), any(), any(), any())).thenReturn(10);

        assertDoesNotThrow(() -> service.broadcastNotification(admin, req));
        verify(audit, times(1)).record(eq(admin), eq("ADMIN_NOTIFICATION_SENT"), eq("NOTIFICATION"), eq(10L), anyString());
    }

    @Test
    void testAIAnalytics() {
        when(jdbc.queryForObject(anyString(), eq(Long.class), any(Object[].class)))
                .thenReturn(150L)  // total
                .thenReturn(25L)   // today
                .thenReturn(40L)   // thumbsUp
                .thenReturn(2L);   // thumbsDown

        when(jdbc.queryForList(anyString())).thenReturn(List.of(
                Map.of("context_type", "CODING", "cnt", 30L),
                Map.of("context_type", "RESUME", "cnt", 20L)
        ));

        AdminDtos.AIAnalyticsView view = service.aiAnalytics();
        assertNotNull(view);
        assertEquals(150L, view.totalRequests());
        assertEquals(25L, view.requestsToday());
        assertEquals(40L, view.thumbsUpFeedback());
        assertEquals(2L, view.thumbsDownFeedback());
        assertTrue(view.requestsByIntent().containsKey("CODING"));
    }

    @Test
    void testPlatformHealth() {
        when(jdbc.queryForObject(eq("SELECT 1"), eq(Integer.class))).thenReturn(1);
        AdminDtos.HealthView health = service.health();
        assertNotNull(health);
        assertEquals("UP", health.application());
        assertEquals("UP", health.database());
    }
}
