package com.studentos.studyplan;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Collection;
import java.util.Optional;

public interface StudyTaskRepository extends JpaRepository<StudyTask, Long> {
    List<StudyTask> findByPlanIdOrderByPriorityDescIdAsc(Long planId);
    List<StudyTask> findByUserIdAndTargetDateOrderByPriorityDescIdAsc(Long userId, LocalDate targetDate);
    List<StudyTask> findByUserIdAndTargetDateBetweenOrderByTargetDateAscPriorityDescIdAsc(Long userId, LocalDate start, LocalDate end);
    Optional<StudyTask> findByIdAndUserId(Long id, Long userId);
    void deleteByPlanIdAndStatus(Long planId, StudyTask.Status status);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update StudyTask t set t.status = :overdue, t.updatedAt = CURRENT_TIMESTAMP "
            + "where t.userId = :userId and t.targetDate between :fromDate and :beforeDate "
            + "and t.status in :statuses")
    int markOverdueTasks(@Param("userId") Long userId,
                         @Param("fromDate") LocalDate fromDate,
                         @Param("beforeDate") LocalDate beforeDate,
                         @Param("statuses") Collection<StudyTask.Status> statuses,
                         @Param("overdue") StudyTask.Status overdue);

    boolean existsByUserIdAndTargetDateAndReferenceTypeAndReferenceIdAndStatusNot(
            Long userId, LocalDate targetDate, String referenceType, Long referenceId, StudyTask.Status status);
}
