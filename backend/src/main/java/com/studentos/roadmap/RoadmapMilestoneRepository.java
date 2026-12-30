package com.studentos.roadmap;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoadmapMilestoneRepository extends JpaRepository<RoadmapMilestone, Long> {

    List<RoadmapMilestone> findByRoadmapIdOrderBySequenceAsc(Long roadmapId);

    Optional<RoadmapMilestone> findFirstByRoadmapIdAndStatusOrderBySequenceAsc(Long roadmapId, RoadmapMilestone.Status status);

    Optional<RoadmapMilestone> findFirstByRoadmapIdAndStatusInOrderBySequenceAsc(Long roadmapId, List<RoadmapMilestone.Status> statuses);

    long countByRoadmapId(Long roadmapId);

    long countByRoadmapIdAndStatus(Long roadmapId, RoadmapMilestone.Status status);

    @Query("""
            SELECT COUNT(m.id) AS total,
                   COUNT(CASE WHEN m.status = :status THEN m.id ELSE NULL END) AS completed
            FROM RoadmapMilestone m
            WHERE m.roadmapId = :roadmapId
            """)
    RoadmapMilestoneProgressProjection getProgressCounts(
            @Param("roadmapId") Long roadmapId,
            @Param("status") RoadmapMilestone.Status status);
}
