package com.studentos.studyplan;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StudyTaskRepository extends JpaRepository<StudyTask, Long> {
    List<StudyTask> findByPlanIdOrderByPriorityDescIdAsc(Long planId);

    @Query("select count(t) as totalTasks, "
            + "coalesce(sum(case when t.status not in :terminalStatuses then 1 else 0 end), 0) as unfinishedTasks "
            + "from StudyTask t where t.planId = :planId")
    PlanTaskStatusCountProjection countPlanTaskStatuses(
            @Param("planId") Long planId,
            @Param("terminalStatuses") List<StudyTask.Status> terminalStatuses);

    List<StudyTask> findByUserIdAndTargetDateOrderByPriorityDescIdAsc(Long userId, LocalDate targetDate);
    List<StudyTask> findByUserIdAndTargetDateBetweenOrderByTargetDateAscPriorityDescIdAsc(Long userId, LocalDate start, LocalDate end);
    Optional<StudyTask> findByIdAndUserId(Long id, Long userId);
    void deleteByPlanIdAndStatus(Long planId, StudyTask.Status status);
    boolean existsByUserIdAndTargetDateAndReferenceTypeAndReferenceIdAndStatusNot(
            Long userId, LocalDate targetDate, String referenceType, Long referenceId, StudyTask.Status status);
}
