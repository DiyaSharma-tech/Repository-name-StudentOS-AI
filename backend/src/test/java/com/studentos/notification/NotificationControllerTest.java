package com.studentos.notification;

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
class NotificationControllerTest {

    @Mock private NotificationService notificationService;
    @Mock private NotificationPreferenceService preferenceService;

    private NotificationController controller;
    private UserPrincipal principal;

    @BeforeEach
    void setUp() {
        controller = new NotificationController(notificationService, preferenceService);
        principal = new UserPrincipal(1L, "Student User", "student@test.com", "ROLE_STUDENT");
    }

    @Test
    void testGetNotificationsEndpoint() {
        Page<NotificationDtos.NotificationView> page = new PageImpl<>(List.of(
                new NotificationDtos.NotificationView(1L, 1L, NotificationType.APPLICATION, "Alert", "Msg", NotificationPriority.NORMAL, null, null, null, false, null, LocalDateTime.now(), null)
        ));
        when(notificationService.getMyNotifications(eq(1L), any(), any())).thenReturn(page);

        ResponseEntity<ApiResponse<Page<NotificationDtos.NotificationView>>> resp = controller.getNotifications(principal, null, 0, 20);
        assertNotNull(resp);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals(1, resp.getBody().data().getTotalElements());
    }

    @Test
    void testGetUnreadCountEndpoint() {
        when(notificationService.getUnreadCount(1L)).thenReturn(4L);

        ResponseEntity<ApiResponse<NotificationDtos.UnreadCountView>> resp = controller.getUnreadCount(principal);
        assertNotNull(resp);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals(4L, resp.getBody().data().count());
    }

    @Test
    void testMarkAsReadEndpoint() {
        ResponseEntity<ApiResponse<Void>> resp = controller.markAsRead(principal, 10L);
        assertNotNull(resp);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        verify(notificationService, times(1)).markAsRead(1L, 10L);
    }

    @Test
    void testMarkAllAsReadEndpoint() {
        ResponseEntity<ApiResponse<Void>> resp = controller.markAllAsRead(principal);
        assertNotNull(resp);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        verify(notificationService, times(1)).markAllAsRead(1L);
    }

    @Test
    void testGetPreferencesEndpoint() {
        when(preferenceService.getPreferences(1L)).thenReturn(
                new NotificationDtos.NotificationPreferenceDto(true, true, true, true, true, true, true, false)
        );

        ResponseEntity<ApiResponse<NotificationDtos.NotificationPreferenceDto>> resp = controller.getPreferences(principal);
        assertNotNull(resp);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertTrue(resp.getBody().data().opportunityEnabled());
    }
}
