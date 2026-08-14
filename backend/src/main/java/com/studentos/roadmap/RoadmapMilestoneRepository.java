package com.studentos.roadmap;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoadmapMilestoneRepository extends JpaRepository<RoadmapMilestone, Long> {

    List<RoadmapMilestone> findByRoadmapIdOrderBySequenceAsc(Long roadmapId);

    Optional<RoadmapMilestone> findFirstByRoadmapIdAndStatusOrderBySequenceAsc(Long roadmapId, RoadmapMilestone.Status status);

    Optional<RoadmapMilestone> findFirstByRoadmapIdAndStatusInOrderBySequenceAsc(Long roadmapId, List<RoadmapMilestone.Status> statuses);

    long countByRoadmapId(Long roadmapId);

    long countByRoadmapIdAndStatus(Long roadmapId, RoadmapMilestone.Status status);
}
