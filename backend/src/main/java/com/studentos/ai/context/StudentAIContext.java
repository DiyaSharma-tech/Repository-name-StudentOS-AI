package com.studentos.ai.context;

import java.util.List;

/**
 * Snapshot of the student's real data, built fresh on every AI request from
 * the existing modules (profile, classroom, coding, roadmap, resume,
 * placement, achievements, activity). Never contains passwords, tokens or
 * secrets.
 */
public record StudentAIContext(
        ProfileInfo profile,
        ClassroomInfo classroom,
        CodingInfo coding,
        RoadmapInfo roadmap,
        ResumeInfo resume,
        PlacementInfo placement,
        InterviewInfo interview,
        List<AchievementInfo> achievements,
        List<ActivityInfo> recentActivities) {

    public record ProfileInfo(
            String name,
            String careerGoal,
            String dreamCompany,
            String college,
            String department,
            String branch,
            Integer semester,
            List<String> skills,
            List<String> interests,
            List<String> favoriteSubjects,
            List<String> weakSubjects) {
    }

    public record ClassroomInfo(
            int overallProgress,
            long completedTopics,
            long totalTopics,
            List<SubjectInfo> subjects) {
    }

    public record SubjectInfo(String name, int progress, long completed, long total) {
    }

    public record CodingInfo(
            long solved,
            long attempted,
            long xp,
            int level,
            int currentStreak,
            List<TopicInfo> topicProgress) {
    }

    public record TopicInfo(String topic, int solvedCount) {
    }

    public record RoadmapInfo(
            boolean hasRoadmap,
            String name,
            int overallProgress,
            long completedMilestones,
            long totalMilestones,
            String currentMilestoneTitle,
            String currentMilestoneStatus,
            String nextMilestoneTitle) {
    }

    public record ResumeInfo(
            boolean hasResume,
            String status,
            Integer score,
            Integer atsScore,
            List<String> missingSkills,
            List<String> matchedKeywords) {
    }

    public record PlacementInfo(
            boolean available,
            Integer overall,
            Integer dsa,
            Integer coreCs,
            Integer resumeScore,
            Integer interview,
            Integer communication) {
    }

    public record InterviewInfo(
            boolean hasAttempts,
            long interviewCount,
            Integer averageScore,
            Integer latestScore,
            Integer highestScore,
            String performanceSummary) {
    }

    public record AchievementInfo(String title, String description, String icon) {
    }

    public record ActivityInfo(String type, String description) {
    }
}
