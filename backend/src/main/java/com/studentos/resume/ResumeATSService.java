package com.studentos.resume;

import com.studentos.profile.StudentProfile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic, explainable ATS-style resume scoring.
 *
 * ATS = 25% keyword + 20% skills + 15% experience + 15% projects
 *      + 10% education + 10% formatting + 5% contact information
 *
 * Every component is computed from resume data with simple, testable rules.
 * The weights are configurable. Overall score blends the ATS with the
 * summary/content quality: overall = 0.85 * ATS + 0.15 * summary.
 */
@Service
public class ResumeATSService {

    private static final Pattern METRIC = Pattern.compile("\\d+\\s*(%|percent)|(reduced|improved|increased|decreased|cuts?|boosted|saved)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern ACTION_VERB = Pattern.compile("\\b(implemented|developed|built|designed|led|created|optimized|engineered|launched|managed|automated)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMBER = Pattern.compile("\\b(\\d{1,3})\\b");

    /**
     * Industry vocabulary used for keyword matching against the career goal,
     * dream company and the student's own skills.
     */
    private static final List<String> INDUSTRY_KEYWORDS = List.of(
            "Java", "Python", "C++", "C#", "JavaScript", "TypeScript", "SQL", "MySQL", "PostgreSQL",
            "MongoDB", "Spring Boot", "Spring", "Hibernate", "REST API", "RESTful", "Docker", "Kubernetes",
            "AWS", "Azure", "Google Cloud", "Git", "GitHub", "CI/CD", "Jenkins", "Linux", "React", "Angular",
            "Node.js", "Express", "HTML", "CSS", "Microservices", "System Design", "Data Structures",
            "Algorithms", "OOP", "DSA", "Machine Learning", "Deep Learning", "TensorFlow", "PyTorch",
            "NLP", "Big Data", "Hadoop", "Spark", "Kafka", "Redis", "OAuth", "JWT", "GraphQL", "Agile",
            "Scrum", "Unit Testing", "JUnit", "TestNG", "Selenium", "Android", "Flutter", "Swift",
            "Go", "Rust", "Shell Scripting", "Cloud Computing", "Networking", "Data Science", "Statistics");

    private int weightKeyword = 25;
    private int weightSkills = 20;
    private int weightExperience = 15;
    private int weightProjects = 15;
    private int weightEducation = 10;
    private int weightFormatting = 10;
    private int weightContact = 5;

    public ResumeATSService(@Value("${studentos.ai.resume.weights.keyword:25}") int weightKeyword,
                            @Value("${studentos.ai.resume.weights.skills:20}") int weightSkills,
                            @Value("${studentos.ai.resume.weights.experience:15}") int weightExperience,
                            @Value("${studentos.ai.resume.weights.projects:15}") int weightProjects,
                            @Value("${studentos.ai.resume.weights.education:10}") int weightEducation,
                            @Value("${studentos.ai.resume.weights.formatting:10}") int weightFormatting,
                            @Value("${studentos.ai.resume.weights.contact:5}") int weightContact) {
        this.weightKeyword = weightKeyword;
        this.weightSkills = weightSkills;
        this.weightExperience = weightExperience;
        this.weightProjects = weightProjects;
        this.weightEducation = weightEducation;
        this.weightFormatting = weightFormatting;
        this.weightContact = weightContact;
    }

    public record ScoreResult(
            int overallScore,
            int atsScore,
            Map<String, Integer> components,
            List<String> matchedKeywords,
            List<String> missingKeywords) {
    }

    public ScoreResult score(Resume resume, List<ResumeEducation> education,
                             List<ResumeExperience> experience, List<ResumeProject> projects,
                             List<ResumeSkill> skills, List<ResumeCertification> certifications,
                             List<ResumeAchievement> achievements, StudentProfile profile) {
        String text = buildText(resume, education, experience, projects, skills, certifications, achievements);

        int contact = contactScore(resume);
        int formatting = formattingScore(resume, education, experience, projects, skills, certifications, achievements, text);
        int educationScore = educationScore(education);
        int experienceScore = experienceScore(experience);
        int projectsScore = projectsScore(projects);
        int skillsScore = skillsScore(skills);

        KeywordMatch keyword = keywordScore(resume, profile, text);
        int summary = summaryScore(resume);

        int totalWeight = weightKeyword + weightSkills + weightExperience + weightProjects
                + weightEducation + weightFormatting + weightContact;
        double ats = (keyword.score() * weightKeyword
                + skillsScore * weightSkills
                + experienceScore * weightExperience
                + projectsScore * weightProjects
                + educationScore * weightEducation
                + formatting * weightFormatting
                + contact * weightContact) / (double) totalWeight;
        int atsRounded = (int) Math.round(ats);
        int overall = (int) Math.round(0.85 * atsRounded + 0.15 * summary);

        Map<String, Integer> components = new LinkedHashMap<>();
        components.put("keywordMatch", keyword.score());
        components.put("skillsMatch", skillsScore);
        components.put("experience", experienceScore);
        components.put("projects", projectsScore);
        components.put("education", educationScore);
        components.put("formatting", formatting);
        components.put("contactInformation", contact);
        components.put("summary", summary);
        components.put("content", (int) Math.round(0.85 * atsRounded + 0.15 * summary));

        return new ScoreResult(overall, atsRounded, components,
                keyword.matched(), keyword.missing());
    }

    // ------------------------------------------------------------------
    // Components (each 0..100)
    // ------------------------------------------------------------------

    private int contactScore(Resume resume) {
        int score = 0;
        if (hasText(resume.getFullName())) score += 40;
        if (isEmail(resume.getEmail())) score += 30;
        if (hasText(resume.getPhone())) score += 30;
        return Math.min(score, 100);
    }

    private int formattingScore(Resume resume, List<ResumeEducation> education,
                                List<ResumeExperience> experience, List<ResumeProject> projects,
                                List<ResumeSkill> skills, List<ResumeCertification> certifications,
                                List<ResumeAchievement> achievements, String text) {
        int score = 0;
        if (hasText(resume.getSummary())) score += 20;
        if (!education.isEmpty()) score += 15;
        if (!skills.isEmpty()) score += 15;
        if (!projects.isEmpty()) score += 15;
        if (!experience.isEmpty()) score += 10;
        if (!certifications.isEmpty()) score += 5;
        if (!achievements.isEmpty()) score += 5;
        if (METRIC.matcher(text).find()) score += 15;
        return Math.min(score, 100);
    }

    private int educationScore(List<ResumeEducation> education) {
        if (education.isEmpty()) return 0;
        boolean anyComplete = education.stream().anyMatch(e -> hasText(e.getInstitution()) && hasText(e.getDegree()));
        boolean anyDates = education.stream().anyMatch(e -> e.getStartDate() != null);
        boolean anyGrade = education.stream().anyMatch(e -> hasText(e.getGrade()));
        int score = 0;
        if (anyComplete) score += 60;
        else if (education.stream().anyMatch(e -> hasText(e.getInstitution()))) score += 30;
        if (anyDates) score += 20;
        if (anyGrade) score += 20;
        return Math.min(score, 100);
    }

    private int experienceScore(List<ResumeExperience> experience) {
        if (experience.isEmpty()) return 0;
        boolean hasRole = experience.stream().anyMatch(e -> hasText(e.getRole()) && hasText(e.getCompany()));
        boolean hasDates = experience.stream().anyMatch(e -> e.getStartDate() != null || e.isCurrentlyWorking());
        boolean hasDescription = experience.stream().anyMatch(e -> hasText(e.getDescription()));
        boolean hasActionVerbs = experience.stream().anyMatch(e ->
                hasText(e.getDescription()) && ACTION_VERB.matcher(e.getDescription()).find());
        boolean hasMetrics = experience.stream().anyMatch(e ->
                hasText(e.getDescription()) && METRIC.matcher(e.getDescription()).find());
        int score = 0;
        if (hasRole) score += 50;
        if (hasDates) score += 20;
        if (hasDescription && hasActionVerbs) score += 15;
        if (hasMetrics) score += 15;
        return Math.min(score, 100);
    }

    private int projectsScore(List<ResumeProject> projects) {
        if (projects.isEmpty()) return 0;
        boolean hasDescription = projects.stream().anyMatch(p -> hasText(p.getName()) && hasText(p.getDescription()));
        boolean hasTech = projects.stream().anyMatch(p -> p.getTechnologies() != null && !p.getTechnologies().isEmpty());
        boolean hasUrl = projects.stream().anyMatch(p -> hasText(p.getGithubUrl()) || hasText(p.getLiveUrl()));
        boolean hasMetrics = projects.stream().anyMatch(p ->
                hasText(p.getDescription()) && METRIC.matcher(p.getDescription()).find());
        int score = 0;
        if (hasDescription) score += 40;
        if (hasTech) score += 20;
        if (hasUrl) score += 20;
        if (hasMetrics) score += 20;
        return Math.min(score, 100);
    }

    private int skillsScore(List<ResumeSkill> skills) {
        if (skills.isEmpty()) return 0;
        int count = skills.size();
        int score;
        if (count <= 3) score = 40;
        else if (count <= 8) score = 70;
        else if (count <= 15) score = 85;
        else score = 100;
        long categories = skills.stream().map(ResumeSkill::getCategory).filter(java.util.Objects::nonNull)
                .distinct().count();
        if (categories >= 3) score += 10;
        if (skills.stream().anyMatch(s -> s.getProficiency() >= 80)) score += 5;
        return Math.min(score, 100);
    }

    private int summaryScore(Resume resume) {
        String summary = resume.getSummary();
        if (!hasText(summary)) return 0;
        int length = summary.trim().length();
        int score;
        if (length < 100) score = 40;
        else if (length < 300) score = 70;
        else score = 90;
        if (METRIC.matcher(summary).find()) score += 10;
        return Math.min(score, 100);
    }

    private KeywordMatch keywordScore(Resume resume, StudentProfile profile, String text) {
        String normalizedText = normalize(text);
        List<String> candidates = new ArrayList<>();
        if (profile != null && hasText(profile.getCareerGoal())) {
            candidates.addAll(splitWords(profile.getCareerGoal()));
        }
        if (profile != null && hasText(profile.getDreamCompany())) {
            candidates.addAll(splitWords(profile.getDreamCompany()));
        }
        if (profile != null && profile.getSkills() != null) {
            candidates.addAll(profile.getSkills());
        }
        candidates.addAll(INDUSTRY_KEYWORDS);
        Map<String, String> byNormalized = new LinkedHashMap<>();
        for (String c : candidates) {
            String normalized = normalize(c);
            if (normalized.length() >= 3) {
                byNormalized.putIfAbsent(normalized, c);
            }
        }
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (Map.Entry<String, String> entry : byNormalized.entrySet()) {
            if (normalizedText.contains(entry.getKey())) {
                matched.add(entry.getValue());
            } else {
                missing.add(entry.getValue());
            }
        }
        if (byNormalized.isEmpty()) {
            return new KeywordMatch(0, List.of(), List.of());
        }
        int score = (int) Math.round(matched.size() * 100.0 / byNormalized.size());
        List<String> missingTop = missing.size() > 12 ? missing.subList(0, 12) : missing;
        List<String> matchedTop = matched.size() > 20 ? matched.subList(0, 20) : matched;
        return new KeywordMatch(score, matchedTop, missingTop);
    }

    private record KeywordMatch(int score, List<String> matched, List<String> missing) {
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private String buildText(Resume resume, List<ResumeEducation> education,
                             List<ResumeExperience> experience, List<ResumeProject> projects,
                             List<ResumeSkill> skills, List<ResumeCertification> certifications,
                             List<ResumeAchievement> achievements) {
        StringBuilder sb = new StringBuilder();
        append(sb, resume.getFullName());
        append(sb, resume.getSummary());
        append(sb, resume.getCareerObjective());
        for (ResumeEducation e : education) {
            append(sb, e.getInstitution());
            append(sb, e.getDegree());
            append(sb, e.getFieldOfStudy());
            append(sb, e.getDescription());
        }
        for (ResumeExperience e : experience) {
            append(sb, e.getCompany());
            append(sb, e.getRole());
            append(sb, e.getDescription());
        }
        for (ResumeProject p : projects) {
            append(sb, p.getName());
            append(sb, p.getDescription());
            if (p.getTechnologies() != null) {
                append(sb, String.join(" ", p.getTechnologies()));
            }
        }
        for (ResumeSkill s : skills) {
            append(sb, s.getSkillName());
        }
        for (ResumeCertification c : certifications) {
            append(sb, c.getName());
            append(sb, c.getIssuer());
            append(sb, c.getDescription());
        }
        for (ResumeAchievement a : achievements) {
            append(sb, a.getTitle());
            append(sb, a.getDescription());
        }
        return sb.toString();
    }

    private static void append(StringBuilder sb, String value) {
        if (hasText(value)) {
            sb.append(' ').append(value);
        }
    }

    private static List<String> splitWords(String text) {
        List<String> words = new ArrayList<>();
        for (String token : text.split("[\\s,;]+")) {
            String cleaned = token.replaceAll("[^\\p{L}\\p{N}.#+-]", "").trim();
            if (cleaned.length() >= 3) {
                words.add(cleaned);
            }
        }
        return words;
    }

    /**
     * Lowercases and removes whitespace/punctuation so "Spring Boot" == "springboot"
     * and "REST API" == "restapi" when comparing.
     */
    static String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9#+.]", "");
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static boolean isEmail(String value) {
        return value != null && value.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    }

    /**
     * Extracts a numeric threshold from a resume/ATS milestone title
     * (e.g. "Improve Resume ATS Score to 80" -> 80), or null when absent.
     */
    public static Integer thresholdFromTitle(String title) {
        if (title == null) {
            return null;
        }
        Matcher matcher = NUMBER.matcher(title);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return null;
    }
}
