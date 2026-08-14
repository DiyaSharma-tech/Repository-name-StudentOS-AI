package com.studentos.activity;

import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActivityEventControllerTest {

    @Mock private ActivityEventService activityEventService;

    private ActivityEventController controller;
    private UserPrincipal principal;

    @BeforeEach
    void setUp() {
        controller = new ActivityEventController(activityEventService);
        principal = new UserPrincipal(1L, "Student User", "student@test.com", "ROLE_STUDENT");
    }

    @Test
    void testRecordEventEndpoint() {
        ActivityDtos.ClientActivityRequest req = new ActivityDtos.ClientActivityRequest(
                ActivityEventType.NEWS_VIEWED, ActivityEntityType.NEWS, 55L, "Read Article", Collections.emptyMap()
        );

        ResponseEntity<ApiResponse<Void>> resp = controller.recordEvent(principal, req, null);
        assertNotNull(resp);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        verify(activityEventService, times(1)).recordClientEvent(eq(1L), eq(req), any());
    }

    @Test
    void testGetMyActivityEndpoint() {
        Page<ActivityDtos.ActivityEventView> mockPage = new PageImpl<>(List.of(
                new ActivityDtos.ActivityEventView(1L, 1L, ActivityEventType.OPPORTUNITY_APPLIED, ActivityEntityType.OPPORTUNITY, 10L, "Applied", null, LocalDateTime.now())
        ));
        when(activityEventService.getUserActivityTimeline(eq(1L), any(), any(), any(), any())).thenReturn(mockPage);

        ResponseEntity<ApiResponse<Page<ActivityDtos.ActivityEventView>>> resp = controller.getMyActivity(principal, null, 0, 20);
        assertNotNull(resp);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals(1, resp.getBody().data().getTotalElements());
    }

    @Test
    void testGetAdminAnalyticsEndpoint() {
        when(activityEventService.getAdminAnalytics()).thenReturn(
                new ActivityDtos.ActivityAnalyticsView(10, 50, 200, 500, 100, 20, 40, 60, 30, 15,
                        Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), Collections.emptyList())
        );

        ResponseEntity<ApiResponse<ActivityDtos.ActivityAnalyticsView>> resp = controller.getAdminAnalytics();
        assertNotNull(resp);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals(10, resp.getBody().data().dailyActiveUsers());
    }
}
