package com.studentos.studyplan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StudyTaskRepository extends JpaRepository<StudyTask, Long> {
    List<StudyTask> findByPlanIdOrderByPriorityDescIdAsc(Long planId);
    List<StudyTask> findByUserIdAndTargetDateOrderByPriorityDescIdAsc(Long userId, LocalDate targetDate);
    List<StudyTask> findByUserIdAndTargetDateBetweenOrderByTargetDateAscPriorityDescIdAsc(Long userId, LocalDate start, LocalDate end);
    List<StudyTask> findByUserIdAndTargetDateBeforeAndStatusIn(
            Long userId, LocalDate targetDate, List<StudyTask.Status> statuses);
    Optional<StudyTask> findByIdAndUserId(Long id, Long userId);
    void deleteByPlanIdAndStatus(Long planId, StudyTask.Status status);
    boolean existsByUserIdAndTargetDateAndReferenceTypeAndReferenceIdAndStatusNot(
            Long userId, LocalDate targetDate, String referenceType, Long referenceId, StudyTask.Status status);
}
