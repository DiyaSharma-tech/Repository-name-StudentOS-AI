package com.studentos.placement;

import com.studentos.activity.ActivityService;
import com.studentos.notification.EventNotificationService;
import com.studentos.placement.dto.NotificationDTO;
import com.studentos.placement.entity.PlacementNotification;
import com.studentos.placement.repository.PlacementNotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Placement notification compatibility layer. The placement module keeps its
 * historical table for older placement screens, and mirrors every event into
 * the central notification feed plus activity-event ledger.
 */
@Service
public class PlacementNotificationService {

    private final PlacementNotificationRepository notificationRepository;
    private final ActivityService activityService;
    private final EventNotificationService eventNotificationService;

    public PlacementNotificationService(PlacementNotificationRepository notificationRepository,
                                        ActivityService activityService,
                                        EventNotificationService eventNotificationService) {
        this.notificationRepository = notificationRepository;
        this.activityService = activityService;
        this.eventNotificationService = eventNotificationService;
    }

    @Transactional
    public PlacementNotification notify(Long userId, String type, String title,
                                        String message, Long referenceId) {
        PlacementNotification n = new PlacementNotification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setReferenceId(referenceId);
        PlacementNotification saved = notificationRepository.save(n);
        activityService.record(userId, "PLACEMENT_" + type, message, referenceId);
        eventNotificationService.placementEvent(userId, type, title, message, referenceId);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<NotificationDTO> recentFor(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markAllRead(Long userId) {
        for (PlacementNotification n : notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)) {
            if (!n.isRead()) {
                n.setRead(true);
            }
        }
        notificationRepository.flush();
    }

    private NotificationDTO toDto(PlacementNotification n) {
        return new NotificationDTO(n.getId(), n.getType(), n.getTitle(), n.getMessage(),
                n.getReferenceId(), n.isRead(), n.getCreatedAt());
    }
}
