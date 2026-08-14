package com.studentos.notification;

import com.studentos.activity.ActivityEntityType;
import com.studentos.activity.ActivityEventService;
import com.studentos.activity.ActivityEventType;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

@Service
public class EventNotificationService {

    private final NotificationService notificationService;
    private final ActivityEventService activityEventService;

    public EventNotificationService(NotificationService notificationService,
                                    ActivityEventService activityEventService) {
        this.notificationService = notificationService;
        this.activityEventService = activityEventService;
    }

    public Notification classroomTopicCompleted(Long userId, Long topicId, String topicTitle, int xpEarned) {
        record(userId, ActivityEventType.CLASSROOM_TOPIC_COMPLETED, ActivityEntityType.LEARNING, topicId,
                "Completed topic \"" + topicTitle + "\"", Map.of("xpEarned", xpEarned));
        return notificationService.send(
                userId,
                NotificationType.LEARNING,
                "Classroom topic completed",
                "You completed \"" + topicTitle + "\"" + xpSuffix(xpEarned) + ".",
                NotificationPriority.NORMAL,
                "CLASSROOM_TOPIC_COMPLETED",
                topicId,
                "/classroom.html",
                null
        );
    }

    public Notification roadmapMilestoneCompleted(Long userId, Long milestoneId, String title, int xpEarned) {
        record(userId, ActivityEventType.ROADMAP_MILESTONE_COMPLETED, ActivityEntityType.ROADMAP, milestoneId,
                "Completed roadmap milestone \"" + title + "\"", Map.of("xpEarned", xpEarned));
        return notificationService.send(
                userId,
                NotificationType.ROADMAP,
                "Roadmap milestone completed",
                "You completed \"" + title + "\"" + xpSuffix(xpEarned) + ".",
                NotificationPriority.HIGH,
                "ROADMAP_MILESTONE_COMPLETED",
                milestoneId,
                "/roadmap.html",
                null
        );
    }

    public Notification codingProblemAttempted(Long userId, Long submissionId, String problemTitle, String status) {
        record(userId, ActivityEventType.CODING_PROBLEM_ATTEMPTED, ActivityEntityType.CODING, submissionId,
                "Submitted coding problem \"" + problemTitle + "\"", Map.of("status", status));
        return notificationService.send(
                userId,
                NotificationType.CODING,
                "Coding submission received",
                "\"" + problemTitle + "\" finished with status " + status + ".",
                NotificationPriority.LOW,
                "CODING_PROBLEM_ATTEMPTED",
                submissionId,
                "/coding.html",
                LocalDateTime.now().plusDays(7)
        );
    }

    public Notification codingProblemSolved(Long userId, Long problemId, String problemTitle, int xpEarned) {
        record(userId, ActivityEventType.CODING_PROBLEM_SOLVED, ActivityEntityType.CODING, problemId,
                "Solved \"" + problemTitle + "\"", Map.of("xpEarned", xpEarned));
        return notificationService.send(
                userId,
                NotificationType.CODING,
                "Problem solved",
                "You solved \"" + problemTitle + "\"" + xpSuffix(xpEarned) + ".",
                NotificationPriority.NORMAL,
                "CODING_PROBLEM_SOLVED",
                problemId,
                "/coding.html",
                null
        );
    }

    public Notification resumeAnalyzed(Long userId, Long resumeId, String resumeTitle, int atsScore) {
        record(userId, ActivityEventType.RESUME_ANALYZED, ActivityEntityType.RESUME, resumeId,
                "Analyzed resume \"" + resumeTitle + "\"", Map.of("atsScore", atsScore));
        NotificationPriority priority = atsScore >= 80 ? NotificationPriority.NORMAL : NotificationPriority.HIGH;
        return notificationService.send(
                userId,
                NotificationType.RESUME,
                "Resume analysis ready",
                "\"" + resumeTitle + "\" was analyzed with an ATS score of " + atsScore + "/100.",
                priority,
                "RESUME_ANALYZED",
                resumeId,
                "/resume-analysis.html",
                null
        );
    }

    public Notification projectCreated(Long userId, Long projectId, String title) {
        record(userId, ActivityEventType.PROJECT_CREATED, ActivityEntityType.PROJECT, projectId,
                "Created portfolio project \"" + title + "\"", Map.of());
        return notificationService.send(
                userId,
                NotificationType.PROJECT,
                "Project added",
                "\"" + title + "\" was added to your portfolio.",
                NotificationPriority.LOW,
                "PROJECT_CREATED",
                projectId,
                "/portfolio.html",
                LocalDateTime.now().plusDays(3)
        );
    }

    public Notification projectImported(Long userId, Long projectId, String title) {
        record(userId, ActivityEventType.PROJECT_IMPORTED, ActivityEntityType.PROJECT, projectId,
                "Imported GitHub project \"" + title + "\"", Map.of());
        return notificationService.send(
                userId,
                NotificationType.PROJECT,
                "GitHub project imported",
                "\"" + title + "\" was imported into your portfolio.",
                NotificationPriority.NORMAL,
                "PROJECT_IMPORTED",
                projectId,
                "/portfolio.html",
                null
        );
    }

    public Notification projectCompleted(Long userId, Long projectId, String title) {
        record(userId, ActivityEventType.PROJECT_COMPLETED, ActivityEntityType.PROJECT, projectId,
                "Completed portfolio project \"" + title + "\"", Map.of("xpEarned", 25));
        return notificationService.send(
                userId,
                NotificationType.PROJECT,
                "Project completed",
                "\"" + title + "\" is marked complete and earned 25 XP.",
                NotificationPriority.NORMAL,
                "PROJECT_COMPLETED",
                projectId,
                "/portfolio.html",
                null
        );
    }

    public Notification projectFeatured(Long userId, Long projectId, String title) {
        record(userId, ActivityEventType.PROJECT_FEATURED, ActivityEntityType.PROJECT, projectId,
                "Featured portfolio project \"" + title + "\"", Map.of());
        return notificationService.send(
                userId,
                NotificationType.PROJECT,
                "Project featured",
                "\"" + title + "\" is now featured in your portfolio.",
                NotificationPriority.LOW,
                "PROJECT_FEATURED",
                projectId,
                "/portfolio.html",
                LocalDateTime.now().plusDays(3)
        );
    }

    public Notification projectTaskCompleted(Long userId, Long projectId, String title) {
        record(userId, ActivityEventType.PROJECT_TASK_COMPLETED, ActivityEntityType.PROJECT, projectId,
                "Completed project task \"" + title + "\"", Map.of("xpEarned", 5));
        return null;
    }

    public Notification projectMilestoneCompleted(Long userId, Long projectId, String title) {
        record(userId, ActivityEventType.PROJECT_MILESTONE_COMPLETED, ActivityEntityType.PROJECT, projectId,
                "Completed project milestone \"" + title + "\"", Map.of("xpEarned", 15));
        return notificationService.send(
                userId,
                NotificationType.PROJECT,
                "Project milestone completed",
                "\"" + title + "\" is complete.",
                NotificationPriority.NORMAL,
                "PROJECT_MILESTONE_COMPLETED",
                projectId,
                "/project-workspace.html",
                null
        );
    }

    public Notification projectAddedToPortfolio(Long userId, Long projectId, String title) {
        record(userId, ActivityEventType.PROJECT_ADDED_TO_PORTFOLIO, ActivityEntityType.PROJECT, projectId,
                "Added project to portfolio \"" + title + "\"", Map.of());
        return notificationService.send(
                userId,
                NotificationType.PROJECT,
                "Project added to portfolio",
                "\"" + title + "\" is now marked portfolio-ready.",
                NotificationPriority.NORMAL,
                "PROJECT_ADDED_TO_PORTFOLIO",
                projectId,
                "/portfolio.html",
                null
        );
    }

    public Notification projectTeamMemberAdded(Long userId, Long projectId, String title) {
        record(userId, ActivityEventType.PROJECT_TEAM_MEMBER_ADDED, ActivityEntityType.PROJECT, projectId,
                "Added team member to project \"" + title + "\"", Map.of());
        return notificationService.send(
                userId,
                NotificationType.PROJECT,
                "Project team updated",
                "A team member was added to \"" + title + "\".",
                NotificationPriority.LOW,
                "PROJECT_TEAM_MEMBER_ADDED",
                projectId,
                "/project-workspace.html",
                LocalDateTime.now().plusDays(3)
        );
    }

    public Notification competitionEvent(Long userId, ActivityEventType eventType, Long referenceId,
                                         String title, String message, String actionUrl) {
        record(userId, eventType, eventType.getDefaultEntityType(), referenceId, title, Map.of());
        return notificationService.send(
                userId,
                NotificationType.PROJECT,
                title,
                message,
                NotificationPriority.NORMAL,
                eventType.name(),
                referenceId,
                actionUrl == null ? "/competitions.html" : actionUrl,
                null
        );
    }

    public Notification achievementUnlocked(Long userId, Long achievementId, String title) {
        record(userId, ActivityEventType.ACHIEVEMENT_UNLOCKED, ActivityEntityType.ACHIEVEMENT, achievementId,
                "Achievement unlocked: " + title, Map.of("achievementTitle", title));
        return notificationService.send(
                userId,
                NotificationType.ACHIEVEMENT,
                "Achievement unlocked",
                "You unlocked \"" + title + "\".",
                NotificationPriority.HIGH,
                "ACHIEVEMENT_UNLOCKED",
                achievementId,
                "/dashboard.html#achievements",
                null
        );
    }

    public Notification mockInterviewCompleted(Long userId, Long interviewId, String title, Integer score) {
        record(userId, ActivityEventType.MOCK_INTERVIEW_COMPLETED, ActivityEntityType.INTERVIEW, interviewId,
                "Completed mock interview \"" + title + "\"", score == null ? Map.of() : Map.of("score", score));
        String scoreText = score == null ? "" : " Your score: " + score + "/100.";
        return notificationService.send(
                userId,
                NotificationType.INTERVIEW,
                "Mock interview completed",
                "\"" + title + "\" is complete." + scoreText,
                NotificationPriority.NORMAL,
                "MOCK_INTERVIEW_COMPLETED",
                interviewId,
                "/interview.html",
                null
        );
    }

    public Notification placementEvent(Long userId, String legacyType, String title, String message, Long referenceId) {
        NotificationType type = mapLegacyPlacementType(legacyType);
        ActivityEventType eventType = mapLegacyPlacementEvent(legacyType);
        record(userId, eventType, eventType.getDefaultEntityType(), referenceId, message, Map.of("legacyType", legacyType == null ? "" : legacyType));
        return notificationService.send(
                userId,
                type,
                title,
                message,
                priorityForLegacyPlacementType(legacyType),
                legacyType == null ? "PLACEMENT_EVENT" : legacyType,
                referenceId,
                placementActionUrl(type),
                null
        );
    }

    public Notification studyPlanReady(Long userId, Long planId, int taskCount, int plannedMinutes) {
        record(userId, ActivityEventType.STUDY_PLAN_GENERATED, ActivityEntityType.STUDY_PLAN, planId,
                "Generated daily study plan", Map.of("taskCount", taskCount, "plannedMinutes", plannedMinutes));
        return notificationService.send(
                userId,
                NotificationType.RECOMMENDATION,
                "Your daily study plan is ready",
                taskCount + " task" + (taskCount == 1 ? "" : "s") + " planned for " + plannedMinutes + " minutes.",
                NotificationPriority.NORMAL,
                "STUDY_PLAN_READY",
                planId,
                "/dashboard.html#study-plan",
                null
        );
    }

    public Notification studyTaskCompleted(Long userId, Long taskId, String title, int xpEarned) {
        record(userId, ActivityEventType.STUDY_TASK_COMPLETED, ActivityEntityType.STUDY_TASK, taskId,
                "Completed study task \"" + title + "\"", Map.of("xpEarned", xpEarned));
        return notificationService.send(
                userId,
                NotificationType.RECOMMENDATION,
                "Study task completed",
                "\"" + title + "\" is complete" + xpSuffix(xpEarned) + ".",
                NotificationPriority.LOW,
                "STUDY_TASK_COMPLETED",
                taskId,
                "/dashboard.html#study-plan",
                LocalDateTime.now().plusDays(3)
        );
    }

    public Notification studyTaskStarted(Long userId, Long taskId, String title) {
        record(userId, ActivityEventType.STUDY_TASK_STARTED, ActivityEntityType.STUDY_TASK, taskId,
                "Started study task \"" + title + "\"", Map.of());
        return null;
    }

    public Notification studyTaskSkipped(Long userId, Long taskId, String title) {
        record(userId, ActivityEventType.STUDY_TASK_SKIPPED, ActivityEntityType.STUDY_TASK, taskId,
                "Skipped study task \"" + title + "\"", Map.of());
        return null;
    }

    public Notification studyTaskRescheduled(Long userId, Long taskId, String title) {
        record(userId, ActivityEventType.STUDY_TASK_RESCHEDULED, ActivityEntityType.STUDY_TASK, taskId,
                "Rescheduled study task \"" + title + "\"", Map.of());
        return notificationService.send(
                userId,
                NotificationType.RECOMMENDATION,
                "Study task rescheduled",
                "\"" + title + "\" was moved to a future plan.",
                NotificationPriority.LOW,
                "STUDY_TASK_RESCHEDULED",
                taskId,
                "/dashboard.html#study-plan",
                LocalDateTime.now().plusDays(3)
        );
    }

    private void record(Long userId,
                        ActivityEventType eventType,
                        ActivityEntityType entityType,
                        Long entityId,
                        String title,
                        Map<String, Object> metadata) {
        activityEventService.recordServerEvent(userId, eventType, entityType, entityId, title, metadata, null);
    }

    private static NotificationType mapLegacyPlacementType(String legacyType) {
        if (legacyType == null) {
            return NotificationType.OPPORTUNITY;
        }
        String normalized = legacyType.toUpperCase();
        if (normalized.contains("APPLICATION") || normalized.startsWith("OPP_")) {
            return NotificationType.APPLICATION;
        }
        if (normalized.contains("INTERVIEW")) {
            return NotificationType.INTERVIEW;
        }
        return NotificationType.OPPORTUNITY;
    }

    private static ActivityEventType mapLegacyPlacementEvent(String legacyType) {
        if (legacyType == null) {
            return ActivityEventType.SYSTEM_NOTIFICATION;
        }
        String normalized = legacyType.toUpperCase();
        if (normalized.equals("APPLICATION_WITHDRAWN")) {
            return ActivityEventType.APPLICATION_WITHDRAWN;
        }
        if (normalized.contains("STATUS") || normalized.contains("SHORTLISTED")
                || normalized.contains("SELECTED") || normalized.contains("REJECTED")
                || normalized.contains("OFFERED")) {
            return ActivityEventType.APPLICATION_STATUS_CHANGED;
        }
        if (normalized.contains("SUBMITTED") || normalized.equals("OPP_APPLIED")) {
            return ActivityEventType.APPLICATION_CREATED;
        }
        if (normalized.contains("INTERVIEW")) {
            return ActivityEventType.INTERVIEW_COMPLETED;
        }
        return ActivityEventType.SYSTEM_NOTIFICATION;
    }

    private static NotificationPriority priorityForLegacyPlacementType(String legacyType) {
        if (legacyType == null) {
            return NotificationPriority.NORMAL;
        }
        String normalized = legacyType.toUpperCase();
        if (normalized.contains("OFFER") || normalized.contains("SELECTED")
                || normalized.contains("INTERVIEW") || normalized.contains("SHORTLISTED")) {
            return NotificationPriority.HIGH;
        }
        return NotificationPriority.NORMAL;
    }

    private static String placementActionUrl(NotificationType type) {
        return type == NotificationType.OPPORTUNITY ? "/opportunities.html" : "/placement.html";
    }

    private static String xpSuffix(int xpEarned) {
        return xpEarned > 0 ? " and earned " + xpEarned + " XP" : "";
    }
}
