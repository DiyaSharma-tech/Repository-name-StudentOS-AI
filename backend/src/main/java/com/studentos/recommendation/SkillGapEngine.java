package com.studentos.recommendation;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SkillGapEngine {

    private static final Map<String, List<BenchmarkSkill>> ROLE_BENCHMARKS = new LinkedHashMap<>();

    record BenchmarkSkill(String name, String priority, String targetLevel, String suggestedAction) {}

    static {
        ROLE_BENCHMARKS.put("Backend Developer", List.of(
                new BenchmarkSkill("Java", "CRITICAL", "Advanced", "Master core Java concurrency, collections, and JVM internals."),
                new BenchmarkSkill("Spring Boot", "CRITICAL", "Advanced", "Build production REST APIs with Spring Security and Data JPA."),
                new BenchmarkSkill("MySQL / SQL", "HIGH", "Intermediate", "Practice indexing, transaction isolation, and query optimization."),
                new BenchmarkSkill("Docker", "HIGH", "Intermediate", "Containerize backend services and configure multi-stage Dockerfiles."),
                new BenchmarkSkill("Redis", "MEDIUM", "Intermediate", "Implement caching layers and rate-limiting patterns."),
                new BenchmarkSkill("System Design", "MEDIUM", "Intermediate", "Learn horizontal scaling, message queues, and load balancing.")
        ));

        ROLE_BENCHMARKS.put("Frontend Developer", List.of(
                new BenchmarkSkill("JavaScript / TypeScript", "CRITICAL", "Advanced", "Master asynchronous JS, ES6+ modules, and TypeScript types."),
                new BenchmarkSkill("React.js", "CRITICAL", "Advanced", "Build responsive components with hooks, state management, and routing."),
                new BenchmarkSkill("CSS & Modern Layouts", "HIGH", "Intermediate", "Master Flexbox, Grid, CSS Variables, and responsive breakpoints."),
                new BenchmarkSkill("Web Performance", "HIGH", "Intermediate", "Optimize Core Web Vitals, asset bundling, and lazy loading."),
                new BenchmarkSkill("REST API Integration", "MEDIUM", "Intermediate", "Handle authentication tokens, error boundaries, and loading states.")
        ));

        ROLE_BENCHMARKS.put("Full Stack Developer", List.of(
                new BenchmarkSkill("Java / Node.js", "CRITICAL", "Advanced", "Build scalable server-side business logic and APIs."),
                new BenchmarkSkill("React / Frontend", "CRITICAL", "Advanced", "Design dynamic user interfaces with clean component hierarchies."),
                new BenchmarkSkill("Relational Database (SQL)", "HIGH", "Intermediate", "Design normalized relational schemas and database indexes."),
                new BenchmarkSkill("Docker & CI/CD", "HIGH", "Intermediate", "Set up automated test pipelines and container deployments.")
        ));

        ROLE_BENCHMARKS.put("AI/ML & Data Scientist", List.of(
                new BenchmarkSkill("Python", "CRITICAL", "Advanced", "Master NumPy, Pandas, and object-oriented Python."),
                new BenchmarkSkill("Machine Learning", "CRITICAL", "Advanced", "Implement Scikit-Learn models, regression, and classification."),
                new BenchmarkSkill("Deep Learning & PyTorch", "HIGH", "Intermediate", "Train neural networks for vision and NLP applications."),
                new BenchmarkSkill("Data Preprocessing & SQL", "HIGH", "Intermediate", "Clean messy datasets and build ETL data pipelines.")
        ));

        ROLE_BENCHMARKS.put("DevOps & Cloud Engineer", List.of(
                new BenchmarkSkill("Linux & Shell Scripting", "CRITICAL", "Advanced", "Master command line automation and system administration."),
                new BenchmarkSkill("Docker & Kubernetes", "CRITICAL", "Advanced", "Manage containerized deployments and cluster orchestration."),
                new BenchmarkSkill("AWS / Cloud Architecture", "HIGH", "Intermediate", "Deploy scalable cloud infrastructure (EC2, S3, RDS, IAM)."),
                new BenchmarkSkill("CI/CD Automation", "HIGH", "Intermediate", "Build GitHub Actions and automated deployment pipelines.")
        ));
    }

    public List<RecommendationDtos.SkillGapView> analyzeGaps(Set<String> currentSkills, String targetRole) {
        String matchedRole = findMatchingRole(targetRole);
        List<BenchmarkSkill> benchmarks = ROLE_BENCHMARKS.getOrDefault(matchedRole, ROLE_BENCHMARKS.get("Backend Developer"));

        Set<String> normalizedCurrent = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (currentSkills != null) {
            normalizedCurrent.addAll(currentSkills);
        }

        List<RecommendationDtos.SkillGapView> gaps = new ArrayList<>();
        for (BenchmarkSkill benchmark : benchmarks) {
            boolean hasSkill = containsSkill(normalizedCurrent, benchmark.name());
            if (!hasSkill) {
                gaps.add(new RecommendationDtos.SkillGapView(
                        benchmark.name(),
                        "None",
                        benchmark.targetLevel(),
                        benchmark.priority(),
                        "Essential for " + matchedRole + " career path.",
                        benchmark.suggestedAction()
                ));
            }
        }

        return gaps;
    }

    private boolean containsSkill(Set<String> skills, String benchmarkName) {
        String cleanBench = benchmarkName.toLowerCase(Locale.ROOT);
        for (String skill : skills) {
            String cleanSkill = skill.toLowerCase(Locale.ROOT);
            if (cleanSkill.contains(cleanBench) || cleanBench.contains(cleanSkill)) {
                return true;
            }
        }
        return false;
    }

    private String findMatchingRole(String targetRole) {
        if (targetRole == null || targetRole.isBlank()) return "Backend Developer";
        for (String key : ROLE_BENCHMARKS.keySet()) {
            if (key.equalsIgnoreCase(targetRole.trim())) return key;
        }
        String lower = targetRole.toLowerCase(Locale.ROOT);
        if (lower.contains("front")) return "Frontend Developer";
        if (lower.contains("full")) return "Full Stack Developer";
        if (lower.contains("ai") || lower.contains("data") || lower.contains("ml")) return "AI/ML & Data Scientist";
        if (lower.contains("cloud") || lower.contains("devops")) return "DevOps & Cloud Engineer";
        return "Backend Developer";
    }
}
