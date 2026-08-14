package com.studentos.aithics;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

/**
 * Builds the Gemini prompt that turns a StudentAIContext snapshot into a
 * strict, machine-validated JSON roadmap.
 */
@Component
public class RoadmapPromptBuilder {

    public static final String JSON_SCHEMA = """
            {
              "title": "string (roadmap title)",
              "description": "string (1-2 sentences)",
              "milestones": [
                {
                  "title": "string",
                  "description": "string (what the student learns/does)",
                  "category": "FOUNDATION | PROGRAMMING | DSA | CORE_CS | PROJECT | RESUME | INTERNSHIP | CODING_TEST | INTERVIEW | PLACEMENT",
                  "sequence": "int (1..N in strict order, unique)",
                  "estimatedHours": "int",
                  "difficulty": "EASY | MEDIUM | HARD",
                  "topicTitle": "string | null (exact title of an existing classroom topic, or null)"
                }
              ]
            }""";

    public String build(StudentAIContext c) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a senior career counselor for computer science students in India.\n")
          .append("Create a personalized, step-by-step placement/learning roadmap for the student described below.\n\n")
          .append("## Student profile\n")
          .append("- Name: ").append(nullToDash(c.name())).append("\n")
          .append("- College: ").append(nullToDash(c.college())).append("\n")
          .append("- Branch: ").append(nullToDash(c.branch())).append("\n")
          .append("- Semester: ").append(c.semester() == null ? "-" : c.semester()).append("\n")
          .append("- Skills: ").append(listOrDash(c.skills())).append("\n")
          .append("- Interests: ").append(listOrDash(c.interests())).append("\n")
          .append("- Favorite subjects: ").append(listOrDash(c.favoriteSubjects())).append("\n")
          .append("- Weak subjects: ").append(listOrDash(c.weakSubjects())).append("\n")
          .append("- Career goal: ").append(nullToDash(c.careerGoal())).append("\n")
          .append("- Dream company: ").append(nullToDash(c.dreamCompany())).append("\n\n")
          .append("## Current progress\n")
          .append("- Classroom overall: ").append(c.classroomOverallProgress()).append("% (")
          .append(c.completedTopics()).append("/").append(c.totalTopics()).append(" topics)\n")
          .append("- Subject progress: ").append(mapOrDash(c.subjectProgress())).append("\n")
          .append("- Coding solved/attempted: ").append(c.codingSolved()).append("/").append(c.codingAttempted()).append("\n")
          .append("- Total XP: ").append(c.totalXp()).append(" (level ").append(c.level()).append(")\n")
          .append("- Resume uploaded: ").append(c.resumeAvailable()).append("\n")
          .append("- Current roadmap: ").append(nullToDash(c.currentRoadmapName()))
          .append(c.currentRoadmapName() == null ? "" : " (" + c.currentRoadmapProgress() + "% complete)").append("\n\n")
          .append("## Rules\n")
          .append("- Produce between 8 and 25 milestones, strictly ordered from foundational to job-ready.\n")
          .append("- Personalize: reference the student's career goal, dream company, weak subjects, and progress.\n")
          .append("- If the student already completed fundamentals, move quickly to advanced topics; do not repeat mastered material.\n")
          .append("- If a milestone maps to an existing classroom subject topic, set topicTitle to its EXACT title; otherwise null.\n")
          .append("- Every milestone must have a concrete description, a category, a difficulty, and estimated hours.\n\n")
          .append("## Response format\n")
          .append("Return ONLY valid JSON, no markdown fences, matching exactly:\n")
          .append(JSON_SCHEMA);
        return sb.toString();
    }

    private static String nullToDash(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }

    private static String listOrDash(List<String> list) {
        return list == null || list.isEmpty() ? "-" : String.join(", ", list);
    }

    private static String mapOrDash(Map<String, Integer> map) {
        if (map == null || map.isEmpty()) {
            return "-";
        }
        return map.entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue() + "%")
                .collect(Collectors.joining(", "));
    }
}
