package com.studentos.roadmap;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoadmapMilestoneRepository extends JpaRepository<RoadmapMilestone, Long> {


    @Query("select m.id as milestoneId, m.title as title from RoadmapMilestone m "
            + "join Roadmap r on r.id = m.roadmapId "
            + "where r.userId = :userId and r.status = :roadmapStatus "
            + "and r.version = (select max(r2.version) from Roadmap r2 "
            + "where r2.userId = :userId and r2.status = :roadmapStatus) "
            + "and m.status in :milestoneStatuses "
            + "order by m.sequence asc")
    Optional<NextRoadmapMilestoneProjection> findNextForUser(
            @Param("userId") Long userId,
            @Param("roadmapStatus") Roadmap.Status roadmapStatus,
            @Param("milestoneStatuses") List<RoadmapMilestone.Status> milestoneStatuses);

    List<RoadmapMilestone> findByRoadmapIdOrderBySequenceAsc(Long roadmapId);

    Optional<RoadmapMilestone> findFirstByRoadmapIdAndStatusOrderBySequenceAsc(Long roadmapId, RoadmapMilestone.Status status);

    Optional<RoadmapMilestone> findFirstByRoadmapIdAndStatusInOrderBySequenceAsc(Long roadmapId, List<RoadmapMilestone.Status> statuses);

    long countByRoadmapId(Long roadmapId);

    long countByRoadmapIdAndStatus(Long roadmapId, RoadmapMilestone.Status status);
}
