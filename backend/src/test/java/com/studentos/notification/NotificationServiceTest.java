package com.studentos.notification;

import com.studentos.admin.AuditLog;
import com.studentos.admin.AuditLogRepository;
import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private NotificationPreferenceService preferenceService;
    @Mock private UserRepository userRepository;
    @Mock private AuditLogRepository auditLogRepository;

    private NotificationService service;

    @BeforeEach
    void setUp() {
        service = new NotificationService(
                notificationRepository, preferenceService, userRepository, auditLogRepository
        );
    }

    @Test
    void testSendNotificationAllowedByPreferences() {
        User user = new User();
        user.setId(1L);
        when(preferenceService.isNotificationAllowed(1L, NotificationType.APPLICATION)).thenReturn(true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));

        Notification notif = service.send(
                1L,
                NotificationType.APPLICATION,
                "Application Shortlisted",
                "You have been shortlisted for Backend Engineer.",
                NotificationPriority.HIGH,
                "APPLICATION",
                100L,
                "/applications.html",
                null
        );

        assertNotNull(notif);
        assertEquals("Application Shortlisted", notif.getTitle());
        assertEquals(NotificationType.APPLICATION, notif.getType());
        assertEquals(NotificationPriority.HIGH, notif.getPriority());
        assertFalse(notif.isRead());
    }

    @Test
    void testSendRejectsExternalAndProtocolRelativeActionUrls() {
        User user = new User();
        user.setId(1L);
        when(preferenceService.isNotificationAllowed(1L, NotificationType.APPLICATION)).thenReturn(true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));

        Notification external = service.send(1L, NotificationType.APPLICATION, "Title", "Message",
                NotificationPriority.NORMAL, null, null, "javascript:alert(1)", null);
        Notification protocolRelative = service.send(1L, NotificationType.APPLICATION, "Title", "Message",
                NotificationPriority.NORMAL, null, null, "//evil.example/path", null);
        Notification safe = service.send(1L, NotificationType.APPLICATION, "Title", "Message",
                NotificationPriority.NORMAL, null, null, "/applications.html?tab=active", null);

        assertNull(external.getActionUrl());
        assertNull(protocolRelative.getActionUrl());
        assertEquals("/applications.html?tab=active", safe.getActionUrl());
    }

    @Test
    void testSendNotificationSuppressedByPreferences() {
        when(preferenceService.isNotificationAllowed(1L, NotificationType.NEWS)).thenReturn(false);

        Notification notif = service.send(
                1L,
                NotificationType.NEWS,
                "Tech News",
                "New Java release available",
                NotificationPriority.LOW,
                "NEWS",
                200L,
                "/news.html",
                null
        );

        assertNull(notif);
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void testSendDedupesSameEntityTypeWithinWindow() {
        User user = new User();
        user.setId(1L);
        Notification existing = new Notification();
        existing.setId(77L);
        existing.setUser(user);
        existing.setType(NotificationType.APPLICATION);
        existing.setEntityType("APPLICATION_STATUS_SHORTLISTED");
        existing.setEntityId(100L);

        when(preferenceService.isNotificationAllowed(1L, NotificationType.APPLICATION)).thenReturn(true);
        when(notificationRepository.findByUserIdAndTypeAndEntityTypeAndEntityIdAndCreatedAtAfter(
                eq(1L), eq(NotificationType.APPLICATION), eq("APPLICATION_STATUS_SHORTLISTED"), eq(100L), any(LocalDateTime.class)))
                .thenReturn(List.of(existing));

        Notification notif = service.send(
                1L,
                NotificationType.APPLICATION,
                "Application shortlisted",
                "Your application was shortlisted.",
                NotificationPriority.HIGH,
                "APPLICATION_STATUS_SHORTLISTED",
                100L,
                "/placement.html",
                null
        );

        assertSame(existing, notif);
        verify(userRepository, never()).findById(anyLong());
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void testSendDoesNotDedupeDifferentEntityTypesForSameEntity() {
        User user = new User();
        user.setId(1L);

        when(preferenceService.isNotificationAllowed(1L, NotificationType.APPLICATION)).thenReturn(true);
        when(notificationRepository.findByUserIdAndTypeAndEntityTypeAndEntityIdAndCreatedAtAfter(
                eq(1L), eq(NotificationType.APPLICATION), eq("APPLICATION_STATUS_INTERVIEW"), eq(100L), any(LocalDateTime.class)))
                .thenReturn(Collections.emptyList());
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));

        Notification notif = service.send(
                1L,
                NotificationType.APPLICATION,
                "Application interview",
                "You moved to interview.",
                NotificationPriority.HIGH,
                "APPLICATION_STATUS_INTERVIEW",
                100L,
                "/placement.html",
                null
        );

        assertNotNull(notif);
        assertEquals("APPLICATION_STATUS_INTERVIEW", notif.getEntityType());
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void testMarkAsReadWithIdorProtection() {
        User user = new User();
        user.setId(1L);
        Notification notif = new Notification();
        notif.setId(10L);
        notif.setUser(user);
        notif.setRead(false);

        when(notificationRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(notif));

        service.markAsRead(1L, 10L);
        assertTrue(notif.isRead());
        assertNotNull(notif.getReadAt());
        verify(notificationRepository, times(1)).save(notif);
    }

    @Test
    void testMarkAsReadNotFoundOrOtherUserThrows() {
        when(notificationRepository.findByIdAndUserId(10L, 2L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> service.markAsRead(2L, 10L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void testAdminBroadcast() {
        User u1 = new User();
        u1.setId(1L);
        u1.setRole(User.Role.STUDENT);

        User u2 = new User();
        u2.setId(2L);
        u2.setRole(User.Role.STUDENT);

        when(userRepository.findAll()).thenReturn(List.of(u1, u2));
        when(userRepository.findById(1L)).thenReturn(Optional.of(u1));
        when(userRepository.findById(2L)).thenReturn(Optional.of(u2));
        when(preferenceService.isNotificationAllowed(anyLong(), eq(NotificationType.ADMIN))).thenReturn(true);

        NotificationDtos.AdminBroadcastRequest req = new NotificationDtos.AdminBroadcastRequest(
                "ALL_USERS",
                "System Maintenance",
                "Platform maintenance scheduled for Sunday.",
                NotificationPriority.HIGH,
                null
        );

        int sent = service.broadcast(99L, req);
        assertEquals(2, sent);
        verify(auditLogRepository, times(1)).save(any(AuditLog.class));
    }
}
