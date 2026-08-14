package com.studentos.studyplan;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class StudyPlanDtos {
    private StudyPlanDtos() {}

    public record PreferenceView(
            int dailyMinutes,
            StudyPreference.Focus preferredFocus,
            StudyPreference.Difficulty preferredDifficulty) {}

    public record PreferenceRequest(
            Integer dailyMinutes,
            StudyPreference.Focus preferredFocus,
            StudyPreference.Difficulty preferredDifficulty) {}

    public record TaskView(
            Long id,
            String title,
            StudyTask.Type type,
            String description,
            int estimatedMinutes,
            StudyTask.Priority priority,
            StudyTask.Source source,
            String reason,
            String actionUrl,
            boolean completed,
            StudyTask.Status status,
            LocalDate targetDate,
            LocalDateTime startedAt,
            LocalDateTime completedAt,
            LocalDateTime createdAt) {}

    public record PlanView(
            Long id,
            LocalDate date,
            int availableMinutes,
            int plannedMinutes,
            int completedTasks,
            int totalTasks,
            int completedMinutes,
            int remainingMinutes,
            String strategy,
            List<TaskView> tasks) {}

    public record DayPlanView(LocalDate date, String dayName, PlanView plan) {}

    public record GoalView(
            Long id,
            String title,
            String description,
            WeeklyGoal.Type type,
            int target,
            int current,
            WeeklyGoal.Status status,
            LocalDate startDate,
            LocalDate endDate) {}

    public record WeekView(
            LocalDate weekStart,
            LocalDate weekEnd,
            List<DayPlanView> days,
            List<GoalView> goals) {}

    public record TaskPatchRequest(StudyTask.Status status) {}

    public record SkipRequest(String reason) {}

    public record ReviewView(
            LocalDate weekStart,
            LocalDate weekEnd,
            int tasksPlanned,
            int tasksCompleted,
            int tasksSkipped,
            int completionRate,
            int plannedMinutes,
            int completedMinutes,
            String biggestImprovement,
            String biggestWeakness,
            String nextWeekPriority) {}
}
