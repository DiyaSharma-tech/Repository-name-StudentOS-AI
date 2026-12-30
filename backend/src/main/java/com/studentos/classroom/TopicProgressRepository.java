package com.studentos.classroom;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TopicProgressRepository extends JpaRepository<TopicProgress, Long> {

    Optional<TopicProgress> findByUserIdAndTopicId(Long userId, Long topicId);

    List<TopicProgress> findByUserIdAndTopicIdIn(Long userId, Collection<Long> topicIds);

    Optional<TopicProgress> findFirstByUserIdAndCompletedFalseAndLastAccessedAtIsNotNullOrderByLastAccessedAtDesc(Long userId);

    boolean existsByUserIdAndTopicId(Long userId, Long topicId);

    long countByUserIdAndCompletedTrue(Long userId);

    @Query("SELECT t.subjectId, COUNT(tp) FROM TopicProgress tp, Topic t " +
            "WHERE tp.topicId = t.id AND tp.userId = :userId " +
            "AND tp.completed = true AND t.active = true GROUP BY t.subjectId")
    List<Object[]> findCompletedTopicCountsBySubjectId(@Param("userId") Long userId);

    @Query("SELECT COUNT(tp) FROM TopicProgress tp " +
            "WHERE tp.userId = :userId AND tp.completed = true " +
            "AND tp.topicId IN (SELECT t.id FROM Topic t WHERE t.subjectId = :subjectId AND t.active = true)")
    long countCompletedByUserInSubject(@Param("userId") Long userId, @Param("subjectId") Long subjectId);

    @Query("SELECT COUNT(tp) FROM TopicProgress tp " +
            "WHERE tp.userId = :userId AND tp.completed = true " +
            "AND tp.topicId IN (SELECT t.id FROM Topic t WHERE t.active = true)")
    long countCompletedByUserInActiveTopics(@Param("userId") Long userId);

    @Query("SELECT tp.topicId FROM TopicProgress tp " +
            "WHERE tp.userId = :userId AND tp.completed = true " +
            "AND tp.topicId IN (SELECT t.id FROM Topic t WHERE t.active = true)")
    List<Long> findCompletedActiveTopicIdsByUserId(@Param("userId") Long userId);
}
