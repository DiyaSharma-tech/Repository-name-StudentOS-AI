package com.studentos.admin;

import com.studentos.common.ApiResponse;
import com.studentos.opportunity.OpportunityApplicationService;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock private AdminUserService userService;
    @Mock private AdminPlatformService platform;
    @Mock private AuditLogService audit;
    @Mock private OpportunityApplicationService opportunityApplicationService;

    private AdminController controller;
    private UserPrincipal adminPrincipal;

    @BeforeEach
    void setUp() {
        controller = new AdminController(userService, platform, audit, opportunityApplicationService);
        adminPrincipal = new UserPrincipal(1L, "Admin", "admin@test.com", "ROLE_ADMIN");
    }

    @Test
    void testDashboardEndpoint() {
        AdminDtos.Dashboard d = new AdminDtos.Dashboard(
                100, 80, 2, 90, 10, 5, 4, 30, 1, 1, 15, 10, 120, 15, 0, List.of()
        );
        when(platform.dashboard()).thenReturn(d);

        ApiResponse<AdminDtos.Dashboard> response = controller.dashboard();
        assertNotNull(response);
        assertTrue(response.success());
        assertEquals(100, response.data().totalUsers());
    }

    @Test
    void testListRolesEndpoint() {
        List<AdminDtos.RoleView> roles = List.of(
                new AdminDtos.RoleView("ADMIN", "Platform admin", 2L),
                new AdminDtos.RoleView("STUDENT", "Student user", 90L)
        );
        when(platform.roles()).thenReturn(roles);

        ApiResponse<List<AdminDtos.RoleView>> response = controller.listRoles();
        assertNotNull(response);
        assertEquals(2, response.data().size());
    }

    @Test
    void testBroadcastNotificationEndpoint() {
        AdminDtos.AdminNotificationRequest req = new AdminDtos.AdminNotificationRequest(
                "System Maintenance", "Platform will undergo updates at 2 AM", "ALL_USERS", null, null, null
        );

        ApiResponse<Void> response = controller.broadcastNotification(adminPrincipal, req);
        assertNotNull(response);
        assertTrue(response.success());
        verify(platform, times(1)).broadcastNotification(adminPrincipal, req);
    }

    @Test
    void testAnalyticsEndpoints() {
        AdminDtos.AnalyticsView overview = new AdminDtos.AnalyticsView(Map.of("students", 90L), List.of());
        when(platform.analytics("overview")).thenReturn(overview);

        ApiResponse<AdminDtos.AnalyticsView> res = controller.analyticsOverview();
        assertNotNull(res);
        assertTrue(res.success());
        assertEquals(90L, res.data().totals().get("students"));

        AdminDtos.AIAnalyticsView ai = new AdminDtos.AIAnalyticsView(200L, 20L, 50L, 1L, Map.of("CODING", 100L), 1500.0);
        when(platform.aiAnalytics()).thenReturn(ai);

        ApiResponse<AdminDtos.AIAnalyticsView> aiRes = controller.analyticsAI();
        assertNotNull(aiRes);
        assertEquals(200L, aiRes.data().totalRequests());
    }

    @Test
    void testHealthEndpoint() {
        when(platform.health()).thenReturn(new AdminDtos.HealthView("UP", "UP", LocalDateTime.now()));
        ApiResponse<AdminDtos.HealthView> res = controller.health();
        assertNotNull(res);
        assertEquals("UP", res.data().application());
        assertEquals("UP", res.data().database());
    }
}
