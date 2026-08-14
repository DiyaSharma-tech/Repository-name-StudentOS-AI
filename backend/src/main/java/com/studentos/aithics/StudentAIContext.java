package com.studentos.aithics;

import java.util.List;
import java.util.Map;

/**
 * Immutable snapshot of everything the AI needs to know about a student
 * when generating a personalized roadmap.
 */
public record StudentAIContext(
        String name,
        String college,
        String branch,
        Integer semester,
        List<String> skills,
        List<String> interests,
        List<String> favoriteSubjects,
        List<String> weakSubjects,
        String careerGoal,
        String dreamCompany,
        Map<String, Integer> subjectProgress,
        int classroomOverallProgress,
        long completedTopics,
        long totalTopics,
        long codingSolved,
        long codingAttempted,
        long totalXp,
        int level,
        boolean resumeAvailable,
        String currentRoadmapName,
        int currentRoadmapProgress) {
}
