package com.studentos.classroom;

/** Aggregated active-topic and completed-topic counts for one subject. */
public interface SubjectTopicProgressProjection {
    Long getSubjectId();
    Long getTotalTopics();
    Long getCompletedTopics();
}
