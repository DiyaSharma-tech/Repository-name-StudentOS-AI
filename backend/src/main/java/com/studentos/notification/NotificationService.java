package com.studentos.notification;

import com.studentos.admin.AuditLog;
import com.studentos.admin.AuditLogRepository;
import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceService preferenceService;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               NotificationPreferenceService preferenceService,
                               UserRepository userRepository,
                               AuditLogRepository auditLogRepository) {
        this.notificationRepository = notificationRepository;
        this.preferenceService = preferenceService;
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public Notification send(Long userId,
                             NotificationType type,
                             String title,
                             String message,
                             NotificationPriority priority,
                             String entityType,
                             Long entityId,
                             String actionUrl,
                             LocalDateTime expiresAt) {
        if (userId == null || type == null || title == null || message == null) {
            return null;
        }

        // Check user preferences
        if (!preferenceService.isNotificationAllowed(userId, type)) {
            log.debug("Notification suppressed by user preferences: user #{} type {}", userId, type);
            return null;
        }

        // Deduplication window: 5 minutes for same user, type, entity type, and entity id.
        // Entity type keeps distinct events on the same entity, e.g. SHORTLISTED then INTERVIEW.
        if (entityId != null) {
            LocalDateTime window = LocalDateTime.now().minusMinutes(5);
            List<Notification> recent = entityType == null || entityType.isBlank()
                    ? notificationRepository.findByUserIdAndTypeAndEntityIdAndCreatedAtAfter(
                            userId, type, entityId, window)
                    : notificationRepository.findByUserIdAndTypeAndEntityTypeAndEntityIdAndCreatedAtAfter(
                            userId, type, entityType, entityId, window);
            if (!recent.isEmpty()) {
                return recent.get(0);
            }
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            log.warn("Cannot send notification: user #{} not found", userId);
            return null;
        }

        Notification n = new Notification();
        n.setUser(user);
        n.setType(type);
        n.setTitle(title.trim());
        n.setMessage(message.trim());
        n.setPriority(priority != null ? priority : NotificationPriority.NORMAL);
        n.setEntityType(entityType);
        n.setEntityId(entityId);
        n.setActionUrl(sanitizeActionUrl(actionUrl));
        n.setExpiresAt(expiresAt);

        return notificationRepository.save(n);
    }

    @Transactional(readOnly = true)
    public Page<NotificationDtos.NotificationView> getMyNotifications(Long userId, Boolean unreadOnly, Pageable pageable) {
        Page<Notification> page;
        if (Boolean.TRUE.equals(unreadOnly)) {
            page = notificationRepository.findByUserIdAndReadOrderByCreatedAtDesc(userId, false, pageable);
        } else {
            page = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        }
        return page.map(this::toDto);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markAsRead(Long userId, Long notificationId) {
        Notification n = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (!n.isRead()) {
            n.setRead(true);
            n.setReadAt(LocalDateTime.now());
            notificationRepository.save(n);
        }
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> unread = notificationRepository.findByUserIdAndReadFalse(userId);
        LocalDateTime now = LocalDateTime.now();
        for (Notification n : unread) {
            n.setRead(true);
            n.setReadAt(now);
        }
        notificationRepository.saveAll(unread);
    }

    @Transactional
    public void deleteNotification(Long userId, Long notificationId) {
        Notification n = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));
        notificationRepository.delete(n);
    }

    @Transactional
    public int broadcast(Long adminUserId, NotificationDtos.AdminBroadcastRequest request) {
        List<User> targetUsers;
        String audience = request.audience().trim().toUpperCase();

        if ("STUDENTS".equalsIgnoreCase(audience)) {
            targetUsers = userRepository.findAll().stream()
                    .filter(u -> u.getRole() == User.Role.STUDENT)
                    .toList();
        } else if ("ADMINS".equalsIgnoreCase(audience)) {
            targetUsers = userRepository.findAll().stream()
                    .filter(u -> u.getRole() != User.Role.STUDENT)
                    .toList();
        } else {
            targetUsers = userRepository.findAll();
        }

        NotificationPriority priority = request.priority() != null ? request.priority() : NotificationPriority.NORMAL;

        int sentCount = 0;
        for (User user : targetUsers) {
            send(
                    user.getId(),
                    NotificationType.ADMIN,
                    request.title(),
                    request.message(),
                    priority,
                    "BROADCAST",
                    null,
                    request.actionUrl(),
                    null
            );
            sentCount++;
        }

        // Record Audit Log for Admin Broadcast
        try {
            AuditLog audit = new AuditLog();
            audit.setActorId(adminUserId != null ? adminUserId : 0L);
            audit.setActorRole("ADMIN");
            audit.setAction("NOTIFICATION_BROADCAST_SENT");
            audit.setTargetType("BROADCAST");
            audit.setTargetId(null);
            audit.setDescription("Broadcast to " + audience + " (" + sentCount + " recipients): " + request.title());
            auditLogRepository.save(audit);
        } catch (Exception ex) {
            log.warn("Failed to record broadcast audit log: {}", ex.getMessage());
        }

        return sentCount;
    }

    /**
     * Notifications may only navigate to same-origin absolute paths.
     * External schemes and protocol-relative URLs are deliberately rejected.
     */
    private String sanitizeActionUrl(String actionUrl) {
        if (actionUrl == null || actionUrl.isBlank()
                || actionUrl.indexOf('\\\\') >= 0
                || actionUrl.chars().anyMatch(Character::isISOControl)) {
            return null;
        }
        try {
            URI uri = new URI(actionUrl.trim());
            String path = uri.getRawPath();
            if (uri.isAbsolute() || uri.getRawAuthority() != null
                    || path == null || !path.startsWith("/") || path.startsWith("//")) {
                return null;
            }
            return uri.toASCIIString();
        } catch (URISyntaxException ex) {
            return null;
        }
    }

    private NotificationDtos.NotificationView toDto(Notification n) {
        return new NotificationDtos.NotificationView(
                n.getId(),
                n.getUser().getId(),
                n.getType(),
                n.getTitle(),
                n.getMessage(),
                n.getPriority(),
                n.getEntityType(),
                n.getEntityId(),
                n.getActionUrl(),
                n.isRead(),
                n.getReadAt(),
                n.getCreatedAt(),
                n.getExpiresAt()
        );
    }
}
