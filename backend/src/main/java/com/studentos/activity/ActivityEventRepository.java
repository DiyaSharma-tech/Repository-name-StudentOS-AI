package com.studentos.activity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ActivityEventRepository extends JpaRepository<ActivityEvent, Long> {

    Page<ActivityEvent> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<ActivityEvent> findByUserIdAndEventTypeOrderByCreatedAtDesc(Long userId, ActivityEventType eventType, Pageable pageable);

    Page<ActivityEvent> findByUserIdAndCreatedAtBetweenOrderByCreatedAtDesc(
            Long userId, LocalDateTime start, LocalDateTime end, Pageable pageable);

    List<ActivityEvent> findByUserIdAndEventTypeAndEntityIdAndCreatedAtAfter(
            Long userId, ActivityEventType eventType, Long entityId, LocalDateTime after);

    long countByEventType(ActivityEventType eventType);

    long countByEventTypeIn(List<ActivityEventType> eventTypes);

    @Query("SELECT COUNT(DISTINCT a.user.id) FROM ActivityEvent a WHERE a.createdAt >= :after")
    long countDistinctActiveUsersSince(@Param("after") LocalDateTime after);

    @Query("SELECT COUNT(a) FROM ActivityEvent a WHERE a.eventType = :eventType AND a.createdAt >= :after")
    long countEventsSince(@Param("eventType") ActivityEventType eventType, @Param("after") LocalDateTime after);
}
