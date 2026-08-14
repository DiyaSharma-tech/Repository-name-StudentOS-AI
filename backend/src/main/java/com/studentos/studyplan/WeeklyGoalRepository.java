package com.studentos.studyplan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface WeeklyGoalRepository extends JpaRepository<WeeklyGoal, Long> {
    List<WeeklyGoal> findByUserIdAndStartDateOrderByIdAsc(Long userId, LocalDate startDate);
    List<WeeklyGoal> findByUserIdAndStartDateBetweenOrderByStartDateAscIdAsc(Long userId, LocalDate start, LocalDate end);
}
