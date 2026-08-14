package com.studentos.resume;

import com.studentos.common.ResourceNotFoundException;
import com.studentos.resume.dto.JobMatchResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic job-description matching. The job description is treated as
 * untrusted text: terms are extracted by matching against a fixed vocabulary,
 * normalized (case/whitespace/punctuation-insensitive), and compared against
 * the resume text. The match score is always matched / total extracted terms.
 */
@Service
public class ResumeMatchingService {

    /**
     * Vocabulary used to extract skills/keywords from a job description.
     * SKILL entries also feed the "missing skills" advice; KEYWORD entries
     * are general job requirements.
     */
    private static final List<Term> VOCABULARY = List.of(
            skill("Java"), skill("Python"), skill("C++"), skill("C#"), skill("JavaScript"),
            skill("TypeScript"), skill("SQL"), skill("MySQL"), skill("PostgreSQL"), skill("MongoDB"),
            skill("Spring Boot"), skill("Spring"), skill("Hibernate"), skill("Docker"), skill("Kubernetes"),
            skill("AWS"), skill("Azure"), skill("Google Cloud"), skill("Git"), skill("GitHub"),
            skill("CI/CD"), skill("Jenkins"), skill("Linux"), skill("React"), skill("Angular"),
            skill("Node.js"), skill("Express"), skill("HTML"), skill("CSS"), skill("Microservices"),
            skill("REST API"), skill("RESTful"), skill("GraphQL"), skill("OAuth"), skill("JWT"),
            skill("Machine Learning"), skill("Deep Learning"), skill("TensorFlow"), skill("PyTorch"),
            skill("NLP"), skill("Kafka"), skill("Redis"), skill("Android"), skill("Flutter"),
            skill("Swift"), skill("Go"), skill("Rust"), skill("Data Science"), skill("Statistics"),
            skill("OOP"), skill("DSA"), skill("Hadoop"), skill("Spark"), skill("Selenium"), skill("JUnit"),
            keyword("System Design"), keyword("Agile"), keyword("Scrum"), keyword("Unit Testing"),
            keyword("Cloud Computing"), keyword("Problem Solving"), keyword("Communication"),
            keyword("Teamwork"), keyword("Leadership"), keyword("Data Structures"), keyword("Algorithms"));

    private record Term(String name, boolean isSkill) {
    }

    private static Term skill(String name) {
        return new Term(name, true);
    }

    private static Term keyword(String name) {
        return new Term(name, false);
    }

    private final ResumeRepository resumeRepository;
    private final ResumeEducationRepository educationRepository;
    private final ResumeExperienceRepository experienceRepository;
    private final ResumeProjectRepository projectRepository;
    private final ResumeSkillRepository skillRepository;
    private final ResumeCertificationRepository certificationRepository;
    private final ResumeAchievementRepository achievementRepository;

    public ResumeMatchingService(ResumeRepository resumeRepository,
                                 ResumeEducationRepository educationRepository,
                                 ResumeExperienceRepository experienceRepository,
                                 ResumeProjectRepository projectRepository,
                                 ResumeSkillRepository skillRepository,
                                 ResumeCertificationRepository certificationRepository,
                                 ResumeAchievementRepository achievementRepository) {
        this.resumeRepository = resumeRepository;
        this.educationRepository = educationRepository;
        this.experienceRepository = experienceRepository;
        this.projectRepository = projectRepository;
        this.skillRepository = skillRepository;
        this.certificationRepository = certificationRepository;
        this.achievementRepository = achievementRepository;
    }

    @Transactional(readOnly = true)
    public JobMatchResponse matchJob(Long userId, Long resumeId, String jobDescription) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));

        String resumeText = ResumeATSService.normalize(buildResumeText(resume));
        String jobText = ResumeATSService.normalize(jobDescription);

        List<String> matchedSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();
        List<String> matchedKeywords = new ArrayList<>();
        List<String> missingKeywords = new ArrayList<>();

        for (Term term : VOCABULARY) {
            if (!jobText.contains(ResumeATSService.normalize(term.name()))) {
                continue;
            }
            if (resumeText.contains(ResumeATSService.normalize(term.name()))) {
                if (term.isSkill()) matchedSkills.add(term.name());
                else matchedKeywords.add(term.name());
            } else {
                if (term.isSkill()) missingSkills.add(term.name());
                else missingKeywords.add(term.name());
            }
        }

        int total = matchedSkills.size() + missingSkills.size();
        int matchScore = total == 0 ? 0 : (int) Math.round(matchedSkills.size() * 100.0 / total);

        List<String> recommendations = new ArrayList<>();
        for (String missing : missingSkills) {
            recommendations.add("Add \"" + missing + "\" to your skills or project descriptions.");
        }
        if (recommendations.size() > 5) {
            recommendations = recommendations.subList(0, 5);
        }
        if (matchScore >= 80 && missingSkills.isEmpty()) {
            recommendations.add("Your resume matches this job description well - tailor the summary to the role before applying.");
        }

        return new JobMatchResponse(matchScore, matchedSkills, missingSkills,
                matchedKeywords, missingKeywords, recommendations);
    }

    private String buildResumeText(Resume resume) {
        StringBuilder sb = new StringBuilder();
        append(sb, resume.getFullName());
        append(sb, resume.getSummary());
        append(sb, resume.getCareerObjective());
        for (ResumeEducation e : educationRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId())) {
            append(sb, e.getInstitution());
            append(sb, e.getDegree());
            append(sb, e.getDescription());
        }
        for (ResumeExperience e : experienceRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId())) {
            append(sb, e.getCompany());
            append(sb, e.getRole());
            append(sb, e.getDescription());
        }
        for (ResumeProject p : projectRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId())) {
            append(sb, p.getName());
            append(sb, p.getDescription());
            if (p.getTechnologies() != null) {
                append(sb, String.join(" ", p.getTechnologies()));
            }
        }
        for (ResumeSkill s : skillRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId())) {
            append(sb, s.getSkillName());
        }
        for (ResumeCertification c : certificationRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId())) {
            append(sb, c.getName());
            append(sb, c.getDescription());
        }
        for (ResumeAchievement a : achievementRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId())) {
            append(sb, a.getTitle());
            append(sb, a.getDescription());
        }
        return sb.toString();
    }

    private static void append(StringBuilder sb, String value) {
        if (value != null && !value.isBlank()) {
            sb.append(' ').append(value);
        }
    }
}
