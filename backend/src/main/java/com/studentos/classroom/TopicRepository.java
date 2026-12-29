package com.studentos.classroom;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TopicRepository extends JpaRepository<Topic, Long> {

    List<Topic> findBySubjectIdAndActiveTrueOrderByDisplayOrderAsc(Long subjectId);

    List<Topic> findBySubjectIdInAndActiveTrueOrderBySubjectIdAscDisplayOrderAsc(Collection<Long> subjectIds);

    long countBySubjectIdAndActiveTrue(Long subjectId);

    Optional<Topic> findByIdAndActiveTrue(Long id);

    Optional<Topic> findFirstByTitleIgnoreCaseAndActiveTrue(String title);
}
