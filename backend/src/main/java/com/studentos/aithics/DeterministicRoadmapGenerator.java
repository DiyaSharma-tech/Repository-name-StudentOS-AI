package com.studentos.aithics;

import com.studentos.roadmap.RoadmapMilestone;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic fallback used when Gemini is unavailable or disabled. Uses
 * the student's career goal, weak subjects, dream company and progress to
 * produce a valid, personalized roadmap spec. It is explicit, structured,
 * and always passes RoadmapSpecValidator - it never fakes an "AI" response
 * (generatedBy is persisted as SYSTEM in this case).
 */
@Component
public class DeterministicRoadmapGenerator {

    public RoadmapSpec generate(StudentAIContext context) {
        String goal = blankToDefault(context.careerGoal(), "Software Development");
        String title = goal + " Roadmap";
        String description = "Personalized " + goal + " roadmap generated from your profile, "
                + "classroom progress and coding activity.";

        List<RoadmapSpec.MilestoneSpec> milestones = new ArrayList<>();
        int seq = 1;

        milestones.add(m("Programming Language Fundamentals",
                "Strengthen core programming: syntax, data types, control flow, functions, OOP. "
                        + (isWeak(context, "programming") ? "Your profile lists programming as a weak area, so plan extra practice." : ""),
                RoadmapMilestone.Category.PROGRAMMING, seq++, 15, RoadmapMilestone.Difficulty.EASY, "Introduction"));

        milestones.add(m("Version Control & Developer Workflow",
                "Learn Git basics, branching, pull requests and how to collaborate on GitHub.",
                RoadmapMilestone.Category.FOUNDATION, seq++, 8, RoadmapMilestone.Difficulty.EASY, null));

        milestones.add(m("Database Fundamentals",
                "SQL, normalization, ER modeling and transactions. Practice writing queries on real datasets.",
                RoadmapMilestone.Category.CORE_CS, seq++, 15, RoadmapMilestone.Difficulty.MEDIUM, "SQL"));

        milestones.add(m("Data Structures & Algorithms Core",
                "Arrays, linked lists, stacks, queues, trees, graphs, hash maps, recursion and complexity analysis."
                        + (isWeak(context, "dsa") ? " DSA is a focus area for you - budget extra problem-solving time." : ""),
                RoadmapMilestone.Category.DSA, seq++, 25, RoadmapMilestone.Difficulty.HARD, null));

        milestones.add(m("Algorithmic Problem Solving",
                "Greedy, divide & conquer, DP and graph algorithms with at least 2 problems per day.",
                RoadmapMilestone.Category.DSA, seq++, 20, RoadmapMilestone.Difficulty.HARD, null));

        milestones.add(m("Computer Science Essentials",
                "Operating systems, computer networks and core CS concepts interviewers expect."
                        + (isWeak(context, "cs") ? " Strengthen your CS fundamentals first." : ""),
                RoadmapMilestone.Category.CORE_CS, seq++, 20, RoadmapMilestone.Difficulty.MEDIUM, null));

        milestones.add(m("Hands-on Project Build",
                "Build and deploy 2 projects that demonstrate the skills above and add them to GitHub.",
                RoadmapMilestone.Category.PROJECT, seq++, 35, RoadmapMilestone.Difficulty.HARD, null));

        milestones.add(m("Resume & ATS Optimization",
                "Rewrite your resume for applicant tracking systems, quantify achievements, and get peer review.",
                RoadmapMilestone.Category.RESUME, seq++, 6, RoadmapMilestone.Difficulty.EASY, null));

        milestones.add(m("Coding Test Practice",
                "Timed practice on mock tests: aptitude, DSA and SQL rounds typical of campus drives.",
                RoadmapMilestone.Category.CODING_TEST, seq++, 18, RoadmapMilestone.Difficulty.MEDIUM, null));

        milestones.add(m("Interview Preparation",
                "Mock interviews, behavioral stories (STAR), and company-specific prep"
                        + (context.dreamCompany() != null && !context.dreamCompany().isBlank()
                        ? " for " + context.dreamCompany() : "")
                        + ". Include core CS quick revisions.",
                RoadmapMilestone.Category.INTERVIEW, seq++, 15, RoadmapMilestone.Difficulty.MEDIUM, null));

        milestones.add(m("Placement Application Sprint",
                "Apply to target companies, track applications, and complete the final readiness checklist.",
                RoadmapMilestone.Category.PLACEMENT, seq++, 10, RoadmapMilestone.Difficulty.EASY, null));

        return new RoadmapSpec(title, description, goal, context.dreamCompany(), milestones);
    }

    private static RoadmapSpec.MilestoneSpec m(String title, String description,
                                               RoadmapMilestone.Category category, int sequence,
                                               int hours, RoadmapMilestone.Difficulty difficulty,
                                               String topicTitle) {
        return new RoadmapSpec.MilestoneSpec(title, description, category, sequence, hours, difficulty, topicTitle);
    }

    private static boolean isWeak(StudentAIContext context, String keyword) {
        return context.weakSubjects() != null && context.weakSubjects().stream()
                .anyMatch(s -> s != null && s.toLowerCase().contains(keyword));
    }

    private static String blankToDefault(String s, String fallback) {
        return s == null || s.isBlank() ? fallback : s.trim();
    }
}
