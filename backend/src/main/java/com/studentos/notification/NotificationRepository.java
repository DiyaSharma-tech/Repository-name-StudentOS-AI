package com.studentos.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<Notification> findByUserIdAndReadOrderByCreatedAtDesc(Long userId, boolean read, Pageable pageable);

    long countByUserIdAndReadFalse(Long userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Notification n set n.read = true, n.readAt = :readAt where n.user.id = :userId and n.read = false")
    int markAllUnreadAsRead(@Param("userId") Long userId, @Param("readAt") LocalDateTime readAt);

    Optional<Notification> findByIdAndUserId(Long id, Long userId);

    Optional<Notification> findFirstByUserIdAndTypeAndEntityIdAndCreatedAtAfterOrderByCreatedAtDesc(
            Long userId, NotificationType type, Long entityId, LocalDateTime after);

    Optional<Notification> findFirstByUserIdAndTypeAndEntityTypeAndEntityIdAndCreatedAtAfterOrderByCreatedAtDesc(
            Long userId, NotificationType type, String entityType, Long entityId, LocalDateTime after);
}
