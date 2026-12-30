package com.studentos.coding;

/** Aggregated active-problem and solved-progress counts for one coding topic. */
public interface CodingTopicProgressProjection {
    CodingProblem.Topic getTopic();
    Long getTotal();
    Long getSolved();
}
