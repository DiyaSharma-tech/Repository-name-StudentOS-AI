package com.studentos.roadmap;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoadmapResourceRepository extends JpaRepository<RoadmapResource, Long> {

    List<RoadmapResource> findByMilestoneIdOrderByIdAsc(Long milestoneId);

    void deleteByMilestoneIdIn(List<Long> milestoneIds);
}
