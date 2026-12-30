package com.studentos.classroom;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    List<Subject> findAllByActiveTrueOrderByDisplayOrderAsc();

    Optional<Subject> findByIdAndActiveTrue(Long id);

    @Query("SELECT s.id AS subjectId, COUNT(t.id) AS totalTopics, COUNT(tp.id) AS completedTopics " +
            "FROM Subject s LEFT JOIN Topic t ON t.subjectId = s.id AND t.active = true " +
            "LEFT JOIN TopicProgress tp ON tp.topicId = t.id AND tp.userId = :userId AND tp.completed = true " +
            "WHERE s.active = true GROUP BY s.id")
    List<SubjectTopicProgressProjection> findActiveSubjectProgress(@Param("userId") Long userId);
}
