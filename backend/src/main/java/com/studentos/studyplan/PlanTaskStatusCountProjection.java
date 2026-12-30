package com.studentos.studyplan;

public interface PlanTaskStatusCountProjection {
    long getTotalTasks();
    long getUnfinishedTasks();
}
