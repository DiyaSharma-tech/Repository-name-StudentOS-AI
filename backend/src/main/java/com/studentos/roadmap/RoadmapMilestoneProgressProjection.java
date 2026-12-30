package com.studentos.roadmap;

/** Aggregate milestone counts used by roadmap progress calculations. */
public interface RoadmapMilestoneProgressProjection {
    Long getTotal();
    Long getCompleted();
}
