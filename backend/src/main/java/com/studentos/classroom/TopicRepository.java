package com.studentos.classroom;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TopicRepository extends JpaRepository<Topic, Long> {

    List<Topic> findBySubjectIdAndActiveTrueOrderByDisplayOrderAsc(Long subjectId);

    long countBySubjectIdAndActiveTrue(Long subjectId);


    @Query("select t.id as topicId, t.title as title, t.estimatedMinutes as estimatedMinutes, s.name as subjectName "
            + "from Topic t join Subject s on s.id = t.subjectId "
            + "where t.active = true and s.active = true "
            + "and not exists (select tp.id from TopicProgress tp "
            + "where tp.userId = :userId and tp.topicId = t.id and tp.completed = true) "
            + "order by s.displayOrder asc, t.displayOrder asc")
    Optional<IncompleteTopicProjection> findFirstIncompleteActiveTopicForUser(@Param("userId") Long userId);

    Optional<Topic> findByIdAndActiveTrue(Long id);

    Optional<Topic> findFirstByTitleIgnoreCaseAndActiveTrue(String title);
}
