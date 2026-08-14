package com.studentos.ai.service;

import com.studentos.ai.context.StudentAIContext;
import com.studentos.ai.context.StudentContextService;
import com.studentos.ai.dto.StudyPlanRequest;
import com.studentos.ai.dto.StudyPlanResponse;
import com.studentos.ai.dto.StudyPlanResponse.Task;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds a deterministic daily study plan from the student's real database
 * state (weak coding topics, next roadmap milestone, weakest subjects,
 * resume gaps). Deterministic so the constraint
 * sum(task.durationMinutes) &lt;= availableMinutes is guaranteed by
 * construction - no AI to correct, works offline too.
 */
@Service
public class StudyPlanService {

    private static final int MIN_TASK_MINUTES = 20;

    private final StudentContextService contextService;

    public StudyPlanService(StudentContextService contextService) {
        this.contextService = contextService;
    }

    @Transactional(readOnly = true)
    public StudyPlanResponse buildPlan(Long userId, StudyPlanRequest request) {
        int available = request.availableMinutes();
        StudentAIContext c = contextService.build(userId);
        List<Task> tasks = new ArrayList<>();
        int remaining = available;

        remaining = addTask(tasks, remaining, firstAvailable(remaining, 60), planCodingTopic(c));
        remaining = addTask(tasks, remaining, firstAvailable(remaining, 60), planRoadmapMilestone(c));
        remaining = addTask(tasks, remaining, firstAvailable(remaining, 45), planWeakSubject(c));
        remaining = addTask(tasks, remaining, firstAvailable(remaining, 30), planResumeGap(c));
        remaining = addTask(tasks, remaining, firstAvailable(remaining, 45), planCodingPractice(c));
        remaining = addTask(tasks, remaining, firstAvailable(remaining, 30), planClassroomGap(c));

        if (tasks.isEmpty()) {
            tasks.add(new Task("Explore your AI Identity", firstAvailable(remaining, 30),
                    "Your StudentOS-AI profile is not complete yet - filling it unlocks personalized plans."));
        }

        if (remaining >= MIN_TASK_MINUTES) {
            tasks.add(new Task("Quick revision of today's material", remaining,
                    "Consolidate what you learned today while it is fresh."));
        }

        int total = tasks.stream().mapToInt(Task::durationMinutes).sum();
        return new StudyPlanResponse(available, total, tasks);
    }

    private int addTask(List<Task> tasks, int remaining, Integer planned, Candidate candidate) {
        if (planned == null || planned < MIN_TASK_MINUTES || candidate == null) {
            return remaining;
        }
        tasks.add(new Task(candidate.title(), planned, candidate.reason()));
        return remaining - planned;
    }

    private static Integer firstAvailable(int remaining, int proposed) {
        int duration = Math.min(remaining, proposed);
        return duration >= MIN_TASK_MINUTES ? duration : null;
    }

    private static Candidate planCodingTopic(StudentAIContext c) {
        if (!c.coding().topicProgress().isEmpty()) {
            StudentAIContext.TopicInfo weakest = c.coding().topicProgress().get(0);
            return new Candidate("Practice " + weakest.topic(),
                    "It is your weakest coding topic with only " + weakest.solvedCount() + " problems solved.");
        }
        return null;
    }

    private static Candidate planRoadmapMilestone(StudentAIContext c) {
        if (c.roadmap().hasRoadmap() && c.roadmap().nextMilestoneTitle() != null) {
            return new Candidate("Work on '" + c.roadmap().nextMilestoneTitle() + "'",
                    "It is your next roadmap milestone (roadmap " + c.roadmap().overallProgress() + "% complete).");
        }
        return null;
    }

    private static Candidate planWeakSubject(StudentAIContext c) {
        StudentAIContext.SubjectInfo weakest = null;
        int weakestPct = 101;
        for (StudentAIContext.SubjectInfo subject : c.classroom().subjects()) {
            if (subject.progress() < weakestPct) {
                weakest = subject;
                weakestPct = subject.progress();
            }
        }
        if (weakest != null && weakestPct < 70) {
            return new Candidate("Study " + weakest.name() + " (weakest subject)",
                    "You have completed only " + weakestPct + "% of this subject's topics.");
        }
        if (!c.profile().weakSubjects().isEmpty()) {
            return new Candidate("Revise " + c.profile().weakSubjects().get(0),
                    "You listed it as a weak subject in your AI Identity.");
        }
        return null;
    }

    private static Candidate planResumeGap(StudentAIContext c) {
        if (c.resume().hasResume() && c.resume().score() != null && c.resume().score() < 75) {
            String gap = c.resume().missingSkills().isEmpty()
                    ? "add the missing keywords from your resume analysis"
                    : "add missing skills such as " + String.join(", ", c.resume().missingSkills());
            return new Candidate("Improve your resume", gap + " - your resume scores " + c.resume().score() + "/100.");
        }
        return null;
    }

    private static Candidate planCodingPractice(StudentAIContext c) {
        if (c.coding().solved() < 10) {
            return new Candidate("Solve beginner coding problems",
                    "You have solved " + c.coding().solved() + " problems so far - early reps build the habit.");
        }
        if (c.coding().currentStreak() > 0) {
            return new Candidate("Keep the coding streak alive (" + c.coding().currentStreak() + " days)",
                    "Streaks compound - a short practice session keeps the momentum.");
        }
        return null;
    }

    private static Candidate planClassroomGap(StudentAIContext c) {
        if (c.classroom().totalTopics() > 0 && c.classroom().overallProgress() < 60) {
            return new Candidate("Close the classroom syllabus gap",
                    "Only " + c.classroom().overallProgress() + "% of your topics are done; catch up on the undone ones.");
        }
        return null;
    }

    private record Candidate(String title, String reason) {
    }
}
