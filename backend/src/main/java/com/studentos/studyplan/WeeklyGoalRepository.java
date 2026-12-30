package com.studentos.studyplan;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface WeeklyGoalRepository extends JpaRepository<WeeklyGoal, Long> {
    List<WeeklyGoal> findByUserIdAndStartDateOrderByIdAsc(Long userId, LocalDate startDate);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update WeeklyGoal g set "
            + "g.current = case when g.current < g.target then g.current + 1 else g.current end, "
            + "g.updatedAt = CURRENT_TIMESTAMP, "
            + "g.status = case when g.current + 1 >= g.target "
            + "then com.studentos.studyplan.WeeklyGoal.Status.COMPLETED "
            + "else com.studentos.studyplan.WeeklyGoal.Status.IN_PROGRESS end "
            + "where g.userId = :userId and g.startDate = :startDate "
            + "and (g.type = :careerType or (:taskType is not null and g.type = :taskType))")
    int incrementMatchingGoalProgress(@Param("userId") Long userId,
                                      @Param("startDate") LocalDate startDate,
                                      @Param("careerType") WeeklyGoal.Type careerType,
                                      @Param("taskType") WeeklyGoal.Type taskType);

    List<WeeklyGoal> findByUserIdAndStartDateBetweenOrderByStartDateAscIdAsc(Long userId, LocalDate start, LocalDate end);
}
