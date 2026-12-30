package com.studentos.classroom;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TopicRepository extends JpaRepository<Topic, Long> {

    List<Topic> findBySubjectIdAndActiveTrueOrderByDisplayOrderAsc(Long subjectId);

    List<Topic> findBySubjectIdInAndActiveTrueOrderBySubjectIdAscDisplayOrderAsc(Collection<Long> subjectIds);

    long countBySubjectIdAndActiveTrue(Long subjectId);

    @Query("SELECT t.subjectId, COUNT(t) FROM Topic t " +
            "WHERE t.active = true AND t.subjectId IN :subjectIds GROUP BY t.subjectId")
    List<Object[]> findActiveTopicCountsBySubjectIds(@Param("subjectIds") Collection<Long> subjectIds);

    Optional<Topic> findByIdAndActiveTrue(Long id);

    Optional<Topic> findFirstByTitleIgnoreCaseAndActiveTrue(String title);
}
