package com.studentos.resume;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentos.achievement.AchievementService;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.notification.EventNotificationService;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.dto.ResumeAnalysisDTO;
import com.studentos.roadmap.RoadmapService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Resume analysis pipeline:
 *
 * 1. Deterministic ATS scoring (ResumeATSService) - always the source of truth.
 * 2. Deterministic strengths / weaknesses / suggestions from the data.
 * 3. Optional AI feedback (ResumeAIService) - supplements, never overrides.
 * 4. Persist a new resume_analysis row (history) and mirror the scores onto
 *    the resume. Awards the RESUME_ANALYZED achievement, records activity,
 *    and auto-completes resume/ATS roadmap milestones when their explicit
 *    threshold is reached.
 */
@Service
public class ResumeAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(ResumeAnalysisService.class);

    private final ResumeRepository resumeRepository;
    private final ResumeEducationRepository educationRepository;
    private final ResumeExperienceRepository experienceRepository;
    private final ResumeProjectRepository projectRepository;
    private final ResumeSkillRepository skillRepository;
    private final ResumeCertificationRepository certificationRepository;
    private final ResumeAchievementRepository achievementRepository;
    private final ResumeAnalysisRepository analysisRepository;
    private final ProfileRepository profileRepository;
    private final ResumeATSService atsService;
    private final ResumeAIService aiService;
    private final AchievementService achievementService;
    private final RoadmapService roadmapService;
    private final EventNotificationService eventNotificationService;
    private final ObjectMapper objectMapper;

    public ResumeAnalysisService(ResumeRepository resumeRepository,
                                 ResumeEducationRepository educationRepository,
                                 ResumeExperienceRepository experienceRepository,
                                 ResumeProjectRepository projectRepository,
                                 ResumeSkillRepository skillRepository,
                                 ResumeCertificationRepository certificationRepository,
                                 ResumeAchievementRepository achievementRepository,
                                 ResumeAnalysisRepository analysisRepository,
                                 ProfileRepository profileRepository,
                                 ResumeATSService atsService,
                                 ResumeAIService aiService,
                                 AchievementService achievementService,
                                 RoadmapService roadmapService,
                                 EventNotificationService eventNotificationService,
                                 ObjectMapper objectMapper) {
        this.resumeRepository = resumeRepository;
        this.educationRepository = educationRepository;
        this.experienceRepository = experienceRepository;
        this.projectRepository = projectRepository;
        this.skillRepository = skillRepository;
        this.certificationRepository = certificationRepository;
        this.achievementRepository = achievementRepository;
        this.analysisRepository = analysisRepository;
        this.profileRepository = profileRepository;
        this.atsService = atsService;
        this.aiService = aiService;
        this.achievementService = achievementService;
        this.roadmapService = roadmapService;
        this.eventNotificationService = eventNotificationService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ResumeAnalysisDTO analyze(Long userId, Long resumeId) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));

        List<ResumeEducation> education = educationRepository.findByResumeIdOrderByDisplayOrderAsc(resumeId);
        List<ResumeExperience> experience = experienceRepository.findByResumeIdOrderByDisplayOrderAsc(resumeId);
        List<ResumeProject> projects = projectRepository.findByResumeIdOrderByDisplayOrderAsc(resumeId);
        List<ResumeSkill> skills = skillRepository.findByResumeIdOrderByDisplayOrderAsc(resumeId);
        List<ResumeCertification> certifications = certificationRepository.findByResumeIdOrderByDisplayOrderAsc(resumeId);
        List<ResumeAchievement> achievements = achievementRepository.findByResumeIdOrderByDisplayOrderAsc(resumeId);
        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);

        ResumeATSService.ScoreResult result = atsService.score(
                resume, education, experience, projects, skills, certifications, achievements, profile);

        DeterministicAnalysis deterministic = buildDeterministic(resume, education, experience,
                projects, skills, certifications, achievements, result);

        boolean aiEnabled = false;
        String aiFeedback = null;
        ResumeAIService.AiFeedback feedback = aiService.analyze(
                buildPlainText(resume, education, experience, projects, skills, certifications, achievements),
                profile == null ? null : profile.getCareerGoal(), result.atsScore(),
                deterministic.missingSkills());
        if (feedback != null) {
            aiEnabled = true;
            aiFeedback = feedback.summaryFeedback();
            mergeUnique(deterministic.strengths(), feedback.strengths());
            mergeUnique(deterministic.weaknesses(), feedback.weaknesses());
            mergeUnique(deterministic.suggestions(), feedback.suggestions());
        }

        ResumeAnalysis analysis = new ResumeAnalysis();
        analysis.setResumeId(resumeId);
        analysis.setOverallScore(result.overallScore());
        analysis.setAtsScore(result.atsScore());
        analysis.setContentScore(result.components().get("content"));
        analysis.setFormattingScore(result.components().get("formatting"));
        analysis.setSkillsScore(result.components().get("skillsMatch"));
        analysis.setExperienceScore(result.components().get("experience"));
        analysis.setEducationScore(result.components().get("education"));
        analysis.setProjectScore(result.components().get("projects"));
        analysis.setKeywordScore(result.components().get("keywordMatch"));
        analysis.setSummaryScore(result.components().get("summary"));
        analysis.setContactScore(result.components().get("contactInformation"));
        analysis.setAiEnabled(aiEnabled);
        analysis.setAnalysisText(aiFeedback);
        analysis.setMatchedKeywords(toJson(result.matchedKeywords()));
        analysis.setMissingKeywords(toJson(result.missingKeywords()));
        analysis.setMissingSkills(toJson(deterministic.missingSkills()));
        analysis.setSuggestions(toJson(deterministic.suggestions()));
        analysis.setStrengths(toJson(deterministic.strengths()));
        analysis.setWeaknesses(toJson(deterministic.weaknesses()));
        analysis.setAnalyzedAt(LocalDateTime.now());
        analysisRepository.save(analysis);

        resume.setStatus(Resume.Status.ANALYZED);
        resume.setScore(result.overallScore());
        resume.setAtsScore(result.atsScore());
        resume.setAnalyzedAt(LocalDateTime.now());
        resumeRepository.save(resume);

        eventNotificationService.resumeAnalyzed(userId, resumeId, resume.getTitle(), result.atsScore());
        achievementService.evaluateResume(userId);
        roadmapService.autoCompleteResumeMilestone(userId, result.atsScore());

        return ResumeAnalysisDTO.from(analysis);
    }

    @Transactional(readOnly = true)
    public ResumeAnalysisDTO getLatestAnalysis(Long userId, Long resumeId) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        return analysisRepository.findFirstByResumeIdOrderByAnalyzedAtDesc(resume.getId())
                .map(ResumeAnalysisDTO::from)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<ResumeAnalysisDTO> getAnalysisHistory(Long userId) {
        List<Resume> resumes = resumeRepository.findByUserIdOrderByUpdatedAtDesc(userId);
        return resumes.stream()
                .flatMap(r -> analysisRepository.findByResumeIdOrderByAnalyzedAtDesc(r.getId()).stream())
                .sorted((a, b) -> b.getAnalyzedAt().compareTo(a.getAnalyzedAt()))
                .map(ResumeAnalysisDTO::from)
                .toList();
    }

    // ------------------------------------------------------------------

    private record DeterministicAnalysis(List<String> strengths, List<String> weaknesses,
                                         List<String> suggestions, List<String> missingSkills) {
    }

    private DeterministicAnalysis buildDeterministic(Resume resume, List<ResumeEducation> education,
                                                     List<ResumeExperience> experience,
                                                     List<ResumeProject> projects, List<ResumeSkill> skills,
                                                     List<ResumeCertification> certifications,
                                                     List<ResumeAchievement> achievements,
                                                     ResumeATSService.ScoreResult result) {
        List<String> strengths = new ArrayList<>();
        List<String> weaknesses = new ArrayList<>();
        List<String> suggestions = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();

        MapSummary map = new MapSummary(result);

        if (hasText(resume.getFullName()) && isEmail(resume.getEmail()) && hasText(resume.getPhone())) {
            strengths.add("Complete contact information (name, email, phone)");
        } else {
            weaknesses.add("Contact information is incomplete - add your name, a valid email and phone number");
            suggestions.add("Add your full name, a valid email and phone number to the personal information section.");
        }

        if (hasText(resume.getSummary())) {
            strengths.add("A professional summary is present");
            if (resume.getSummary().trim().length() < 100) {
                weaknesses.add("Summary is too short (under 100 characters)");
                suggestions.add("Expand your summary to 2-3 sentences describing your strengths and career goal.");
            }
        } else {
            weaknesses.add("No professional summary");
            suggestions.add("Add a professional summary describing your strengths and your \"" + blankTo(resume.getCareerObjective(), "career goal") + "\".");
        }

        if (projects.isEmpty()) {
            weaknesses.add("No projects section");
            suggestions.add("Add a Projects section with at least 2 projects and the technologies you used.");
        } else if (projects.stream().noneMatch(p -> hasText(p.getDescription()))) {
            weaknesses.add("Project descriptions are missing");
            suggestions.add("Describe what each project does and what your role was.");
        }
        if (projects.stream().anyMatch(p -> hasText(p.getDescription())
                && p.getDescription().matches("(?s).*\\d+\\s*%|(?s).*\\d+\\s*percent"))) {
            strengths.add("Project outcomes are quantified with measurable results");
        }

        if (experience.isEmpty()) {
            weaknesses.add("No work experience section");
            suggestions.add("Add an Experience section with your role, company and dates, using strong action verbs.");
        } else if (experience.stream().anyMatch(e -> hasText(e.getDescription())
                && hasActionVerbs(e.getDescription()))) {
            strengths.add("Experience uses strong action verbs");
        }
        if (experience.stream().anyMatch(e -> hasText(e.getDescription())
                && e.getDescription().matches("(?s).*\\d+\\s*%|(?s).*\\d+\\s*percent"))) {
            strengths.add("Experience includes quantified achievements");
        }
        if (experience.stream().noneMatch(e -> hasText(e.getDescription())
                && (hasActionVerbs(e.getDescription())
                || e.getDescription().matches("(?s).*\\d+\\s*%|(?s).*\\d+\\s*percent")))) {
            weaknesses.add("No quantified achievements - add measurable outcomes");
            suggestions.add("Add measurable outcomes to your experience, e.g. \"Reduced API response time by 30%\".");
        }

        if (skills.isEmpty()) {
            weaknesses.add("No skills section");
            suggestions.add("Add a Skills section covering programming languages, frameworks, databases and tools.");
        } else {
            long categories = skills.stream().map(ResumeSkill::getCategory).filter(java.util.Objects::nonNull)
                    .distinct().count();
            if (skills.size() >= 4 && categories >= 3) {
                strengths.add("Good skills coverage - " + skills.size() + " skills across " + categories + " categories");
            }
        }

        if (education.stream().anyMatch(e -> hasText(e.getInstitution()) && hasText(e.getDegree()))) {
            strengths.add("Education details are complete");
        } else if (!education.isEmpty()) {
            weaknesses.add("Education section is incomplete");
            suggestions.add("Add institution, degree and dates to your education section.");
        }

        if (!certifications.isEmpty()) {
            strengths.add("Certifications add credibility");
        }

        if (!result.matchedKeywords().isEmpty()) {
            strengths.add("Good keyword alignment: " + String.join(", ", take(result.matchedKeywords(), 4)));
        }
        if (!result.missingKeywords().isEmpty()) {
            List<String> top = take(result.missingKeywords(), 6);
            weaknesses.add("Missing keywords for your goal: " + String.join(", ", top));
            suggestions.add("Add the missing keywords to your summary, skills or projects: " + String.join(", ", top));
            missingSkills.addAll(top);
        }
        if (map.keyword() < 50) {
            suggestions.add("Strengthen keyword coverage so your resume matches your target role better.");
        }

        if (map.ats() < 70) {
            suggestions.add("Your ATS score is " + map.ats() + ". Apply the suggestions above to reach 80+.");
        } else if (map.ats() >= 80) {
            strengths.add("ATS score " + map.ats() + "/100 is strong - keep refining with quantified outcomes");
        }

        return new DeterministicAnalysis(cap(strengths, 8), cap(weaknesses, 6), cap(suggestions, 8), missingSkills);
    }

    private record MapSummary(ResumeATSService.ScoreResult result) {
        int ats() { return result.atsScore(); }
        int keyword() { return result.components().get("keywordMatch"); }
    }

    private String buildPlainText(Resume resume, List<ResumeEducation> education,
                                  List<ResumeExperience> experience, List<ResumeProject> projects,
                                  List<ResumeSkill> skills, List<ResumeCertification> certifications,
                                  List<ResumeAchievement> achievements) {
        StringBuilder sb = new StringBuilder();
        if (hasText(resume.getFullName())) sb.append(resume.getFullName()).append('\n');
        if (hasText(resume.getSummary())) sb.append(resume.getSummary()).append('\n');
        if (hasText(resume.getCareerObjective())) sb.append(resume.getCareerObjective()).append('\n');
        for (ResumeEducation e : education) {
            if (hasText(e.getInstitution())) sb.append(e.getInstitution()).append(", ").append(blankTo(e.getDegree(), "")).append('\n');
        }
        for (ResumeExperience e : experience) {
            sb.append(blankTo(e.getRole(), "")).append(" - ").append(blankTo(e.getCompany(), "")).append('\n');
            if (hasText(e.getDescription())) sb.append(e.getDescription()).append('\n');
        }
        for (ResumeProject p : projects) {
            sb.append(blankTo(p.getName(), "")).append(": ").append(blankTo(p.getDescription(), "")).append('\n');
        }
        for (ResumeSkill s : skills) {
            sb.append(s.getSkillName()).append(", ");
        }
        return sb.toString();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static boolean isEmail(String value) {
        return value != null && value.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static boolean hasActionVerbs(String text) {
        return text != null && text.matches("(?s).*\\b(implemented|developed|built|designed|led|created|optimized|engineered|launched|managed|automated)\\b.*");
    }

    private static List<String> take(List<String> list, int max) {
        return list.size() > max ? list.subList(0, max) : list;
    }

    private static List<String> cap(List<String> list, int max) {
        return list.size() > max ? list.subList(0, max) : list;
    }

    private static void mergeUnique(List<String> target, List<String> additions) {
        for (String addition : additions) {
            if (addition == null || addition.isBlank()) {
                continue;
            }
            boolean duplicate = target.stream().anyMatch(existing -> existing.equalsIgnoreCase(addition));
            if (!duplicate) {
                target.add(addition);
            }
        }
    }

    private String toJson(List<String> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize resume analysis list", e);
            return "[]";
        }
    }
}
