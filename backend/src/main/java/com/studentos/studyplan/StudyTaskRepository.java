package com.studentos.studyplan;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StudyTaskRepository extends JpaRepository<StudyTask, Long> {
    List<StudyTask> findByPlanIdOrderByPriorityDescIdAsc(Long planId);

    @Query("select coalesce(sum(t.estimatedMinutes), 0) from StudyTask t "
            + "where t.planId = :planId and t.status <> :skippedStatus")
    long sumPlannedMinutesExcludingStatus(@Param("planId") Long planId,
                                          @Param("skippedStatus") StudyTask.Status skippedStatus);
    List<StudyTask> findByUserIdAndTargetDateOrderByPriorityDescIdAsc(Long userId, LocalDate targetDate);
    List<StudyTask> findByUserIdAndTargetDateBetweenOrderByTargetDateAscPriorityDescIdAsc(Long userId, LocalDate start, LocalDate end);
    Optional<StudyTask> findByIdAndUserId(Long id, Long userId);
    void deleteByPlanIdAndStatus(Long planId, StudyTask.Status status);
    boolean existsByUserIdAndTargetDateAndReferenceTypeAndReferenceIdAndStatusNot(
            Long userId, LocalDate targetDate, String referenceType, Long referenceId, StudyTask.Status status);
}
