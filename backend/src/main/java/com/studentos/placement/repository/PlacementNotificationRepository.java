package com.studentos.placement.repository;

import com.studentos.placement.entity.PlacementNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlacementNotificationRepository extends JpaRepository<PlacementNotification, Long> {

    List<PlacementNotification> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<PlacementNotification> findTop10ByUserIdOrderByCreatedAtDesc(Long userId);

    long countByUserIdAndReadFalse(Long userId);

    boolean existsByUserIdAndTypeAndReferenceId(Long userId, String type, Long referenceId);
}
