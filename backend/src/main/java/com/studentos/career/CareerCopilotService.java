package com.studentos.career;

import com.studentos.ai.provider.AIProvider;
import com.studentos.classroom.ProgressService;
import com.studentos.classroom.dto.ClassroomProgressDTO;
import com.studentos.coding.CodingSubmissionRepository;
import com.studentos.coding.CodingTopicProgressRepository;
import com.studentos.interview.dto.InterviewAnalyticsDTO;
import com.studentos.interview.service.InterviewAnalyticsService;
import com.studentos.opportunity.OpportunityMatchService;
import com.studentos.opportunity.OpportunityRecommendationService;
import com.studentos.opportunity.dto.OpportunityMatchDTO;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.entity.OpportunityApplication;
import com.studentos.opportunity.repository.OpportunityApplicationRepository;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.placement.PlacementReadiness;
import com.studentos.placement.PlacementService;
import com.studentos.portfolio.PortfolioDtos;
import com.studentos.portfolio.PortfolioService;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.*;
import com.studentos.studyplan.StudyPlannerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class CareerCopilotService {

    private final ProfileRepository profileRepository;
    private final ProgressService progressService;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final CodingTopicProgressRepository codingTopicProgressRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeSkillRepository resumeSkillRepository;
    private final ResumeProjectRepository resumeProjectRepository;
    private final ResumeAnalysisRepository resumeAnalysisRepository;
    private final InterviewAnalyticsService interviewAnalyticsService;
    private final PlacementService placementService;
    private final OpportunityRecommendationService opportunityRecommendationService;
    private final OpportunityMatchService opportunityMatchService;
    private final OpportunityRepository opportunityRepository;
    private final OpportunityApplicationRepository applicationRepository;
    private final StudyPlannerService studyPlannerService;
    private final PortfolioService portfolioService;
    private final AIProvider aiProvider;

    @Autowired
    public CareerCopilotService(ProfileRepository profileRepository,
                                ProgressService progressService,
                                CodingSubmissionRepository codingSubmissionRepository,
                                CodingTopicProgressRepository codingTopicProgressRepository,
                                ResumeRepository resumeRepository,
                                ResumeSkillRepository resumeSkillRepository,
                                ResumeProjectRepository resumeProjectRepository,
                                ResumeAnalysisRepository resumeAnalysisRepository,
                                InterviewAnalyticsService interviewAnalyticsService,
                                PlacementService placementService,
                                OpportunityRecommendationService opportunityRecommendationService,
                                OpportunityMatchService opportunityMatchService,
                                OpportunityRepository opportunityRepository,
                                OpportunityApplicationRepository applicationRepository,
                                StudyPlannerService studyPlannerService,
                                PortfolioService portfolioService,
                                @Autowired(required = false) AIProvider aiProvider) {
        this.profileRepository = profileRepository;
        this.progressService = progressService;
        this.codingSubmissionRepository = codingSubmissionRepository;
        this.codingTopicProgressRepository = codingTopicProgressRepository;
        this.resumeRepository = resumeRepository;
        this.resumeSkillRepository = resumeSkillRepository;
        this.resumeProjectRepository = resumeProjectRepository;
        this.resumeAnalysisRepository = resumeAnalysisRepository;
        this.interviewAnalyticsService = interviewAnalyticsService;
        this.placementService = placementService;
        this.opportunityRecommendationService = opportunityRecommendationService;
        this.opportunityMatchService = opportunityMatchService;
        this.opportunityRepository = opportunityRepository;
        this.applicationRepository = applicationRepository;
        this.studyPlannerService = studyPlannerService;
        this.portfolioService = portfolioService;
        this.aiProvider = aiProvider;
    }

    @Transactional(readOnly = true)
    public CareerDtos.CareerResponse build(Long userId) {
        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        String targetRole = targetRole(profile);
        ClassroomProgressDTO learning = progressService.getOverallProgress(userId);
        Resume resume = resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId).orElse(null);
        ResumeAnalysis analysis = resume == null ? null
                : resumeAnalysisRepository.findFirstByResumeIdOrderByAnalyzedAtDesc(resume.getId()).orElse(null);
        InterviewAnalyticsDTO interview = interviewAnalyticsService.getAnalytics(userId);
        Optional<PlacementReadiness> placement = placementService.getForUser(userId);
        long solved = codingSubmissionRepository.countSolvedByUserId(userId);
        long attempted = codingSubmissionRepository.countAttemptedByUserId(userId) + solved;

        CareerDtos.SkillGapView skillGap = skillGap(userId, profile, targetRole, resume, learning);
        CareerDtos.ResumeCareerView resumeView = resumeView(resume, analysis, skillGap);
        CareerDtos.CodingCareerView codingView = codingView(userId, solved, attempted);
        CareerDtos.InterviewCareerView interviewView = interviewView(interview);
        CareerDtos.ProjectCareerView projectView = projectView(userId, targetRole);
        CareerDtos.ApplicationPipelineView pipeline = pipeline(userId);
        List<CareerDtos.OpportunityCareerView> opportunities = opportunities(userId);
        CareerDtos.CareerReadinessView readiness = readiness(profile, learning, resumeView, codingView, interviewView, placement, pipeline);
        CareerDtos.NextActionView next = nextAction(readiness, skillGap, resumeView, codingView, interviewView, projectView, pipeline);

        return new CareerDtos.CareerResponse(
                new CareerDtos.CareerProfileView(
                        profile == null ? null : profile.getCareerGoal(),
                        targetRole,
                        profile == null ? null : profile.getDreamCompany(),
                        profile == null ? null : profile.getBranch(),
                        profile == null ? null : profile.getSemester(),
                        normalizeDisplay(profile == null ? List.of() : profile.getSkills())),
                readiness,
                skillGap,
                resumeView,
                codingView,
                interviewView,
                projectView,
                opportunities,
                pipeline,
                next);
    }

    @Transactional(readOnly = true)
    public CareerDtos.AskResponse ask(Long userId, String question) {
        CareerDtos.CareerResponse context = build(userId);
        String safeQuestion = question == null ? "" : question.trim();
        if (safeQuestion.isBlank() || safeQuestion.length() > 600) {
            return new CareerDtos.AskResponse(
                    "Ask a concise career question about readiness, skills, resume, interviews or opportunities.",
                    false,
                    List.of(context.nextBestAction()));
        }
        if (aiProvider != null && aiProvider.isEnabled()) {
            try {
                String answer = aiProvider.generate(careerSystemPrompt(), careerUserPrompt(context, safeQuestion));
                return new CareerDtos.AskResponse(answer, true, actions(context));
            } catch (RuntimeException ignored) {
                // deterministic fallback below
            }
        }
        String fallback = "Based on your current StudentOS data, your main focus is "
                + context.readiness().weakestArea() + ". Next: "
                + context.nextBestAction().title() + " because " + context.nextBestAction().reason();
        return new CareerDtos.AskResponse(fallback, false, actions(context));
    }

    @Transactional
    public CareerDtos.NextActionView syncStudyPlan(Long userId) {
        studyPlannerService.generateToday(userId);
        return build(userId).nextBestAction();
    }

    private CareerDtos.CareerReadinessView readiness(StudentProfile profile,
                                                     ClassroomProgressDTO learning,
                                                     CareerDtos.ResumeCareerView resume,
                                                     CareerDtos.CodingCareerView coding,
                                                     CareerDtos.InterviewCareerView interview,
                                                     Optional<PlacementReadiness> placement,
                                                     CareerDtos.ApplicationPipelineView pipeline) {
        List<CareerDtos.ReadinessDimension> dims = new ArrayList<>();
        int profileScore = profile == null ? 0 : scoreProfile(profile);
        dims.add(new CareerDtos.ReadinessDimension("PROFILE", profileScore, "PROFILE",
                "Career goal, branch, semester and skills from AI Identity."));
        if (learning.totalTopics() > 0) {
            dims.add(new CareerDtos.ReadinessDimension("LEARNING", learning.overallProgress(), "CLASSROOM",
                    "Overall classroom topic completion."));
        }
        if (coding.attempted() > 0 || coding.solved() > 0) {
            dims.add(new CareerDtos.ReadinessDimension("CODING",
                    coding.successRate() == null ? scoreSolved(coding.solved()) : Math.max(scoreSolved(coding.solved()), coding.successRate()),
                    "CODING", "Problems solved and accepted submission rate."));
        }
        dims.add(new CareerDtos.ReadinessDimension("RESUME", resume.atsScore(), "RESUME",
                resume.available() ? "Latest resume ATS score." : "No analyzed resume is available."));
        dims.add(new CareerDtos.ReadinessDimension("INTERVIEW", interview.averageScore(), "MOCK_INTERVIEW",
                interview.available() ? "Average mock interview score." : "No mock interview score is available."));
        placement.ifPresent(p -> dims.add(new CareerDtos.ReadinessDimension("PLACEMENT", p.getOverall(), "PLACEMENT",
                "Existing placement readiness calculation.")));
        if (pipeline.applied() > 0) {
            dims.add(new CareerDtos.ReadinessDimension("APPLICATIONS", pipeline.conversionRate(), "APPLICATION",
                    "Application conversion from actual tracked statuses."));
        }
        List<Integer> evidenceScores = dims.stream()
                .filter(d -> !"PROFILE".equals(d.name()))
                .map(CareerDtos.ReadinessDimension::score)
                .filter(Objects::nonNull)
                .toList();
        Integer overall = evidenceScores.size() < 2 ? null
                : (int) Math.round(evidenceScores.stream().mapToInt(Integer::intValue).average().orElse(0));
        String weakest = dims.stream().filter(d -> d.score() != null && !"PROFILE".equals(d.name()))
                .min(Comparator.comparingInt(CareerDtos.ReadinessDimension::score))
                .map(CareerDtos.ReadinessDimension::name).orElse("PROFILE");
        CareerDtos.ReadinessState state = state(overall, dims);
        return new CareerDtos.CareerReadinessView(overall, state, weakest, dims);
    }

    private CareerDtos.SkillGapView skillGap(Long userId, StudentProfile profile, String targetRole,
                                             Resume resume, ClassroomProgressDTO learning) {
        Set<String> current = new LinkedHashSet<>(normalize(profile == null ? List.of() : profile.getSkills()));
        Set<String> projectSkills = new LinkedHashSet<>(normalize(portfolioService.projectSkillEvidence(userId)));
        Set<String> resumeSkills = new LinkedHashSet<>();
        if (resume != null) {
            resumeSkillRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId())
                    .forEach(s -> resumeSkills.add(normalize(s.getSkillName())));
            current.addAll(resumeSkills);
        }
        current.addAll(projectSkills);
        Set<String> target = targetSkills(targetRole);
        current.addAll(opportunityRequiredSkills(userId, 3));
        List<CareerDtos.SkillEvidenceView> evidence = new ArrayList<>();
        List<String> strong = new ArrayList<>();
        List<String> developing = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        List<String> insufficient = new ArrayList<>();
        for (String skill : target) {
            List<String> sources = new ArrayList<>();
            if (profile != null && normalize(profile.getSkills()).contains(skill)) sources.add("PROFILE");
            if (resumeSkills.contains(skill)) sources.add("RESUME");
            if (projectSkills.contains(skill)) sources.add("PROJECT");
            learning.subjects().stream()
                    .filter(s -> normalize(s.subjectName()).contains(skill) && s.progressPercentage() >= 70)
                    .findFirst().ifPresent(s -> sources.add("CLASSROOM"));
            int score = Math.min(100, sources.size() * 35 + (current.contains(skill) ? 20 : 0));
            CareerDtos.SkillConfidence confidence = confidence(score, sources);
            evidence.add(new CareerDtos.SkillEvidenceView(display(skill), confidence, sources, score));
            if (confidence == CareerDtos.SkillConfidence.HIGH) strong.add(display(skill));
            else if (confidence == CareerDtos.SkillConfidence.MEDIUM || current.contains(skill)) developing.add(display(skill));
            else if (current.contains(skill)) insufficient.add(display(skill));
            else missing.add(display(skill));
        }
        return new CareerDtos.SkillGapView(targetRole, strong, developing, missing, insufficient, evidence);
    }

    private CareerDtos.ResumeCareerView resumeView(Resume resume, ResumeAnalysis analysis, CareerDtos.SkillGapView gap) {
        if (resume == null) {
            return new CareerDtos.ResumeCareerView(false, null, null, null, List.of(),
                    List.of("Upload or build a resume to unlock career analysis."));
        }
        List<String> missing = analysis == null ? gap.missingSkills()
                : com.studentos.resume.dto.ResumeAnalysisDTO.parseList(analysis.getMissingSkills());
        int covered = gap.strongSkills().size() + gap.developingSkills().size();
        int total = covered + gap.missingSkills().size() + gap.insufficientEvidence().size();
        Integer alignment = total == 0 ? null : (int) Math.round(100.0 * covered / total);
        List<String> recs = new ArrayList<>();
        if (resume.getAtsScore() == null || resume.getAtsScore() < 75) recs.add("Improve ATS keywords and project descriptions.");
        if (!gap.missingSkills().isEmpty()) recs.add("Add evidence for " + String.join(", ", limit(gap.missingSkills(), 3)) + ".");
        if (resumeProjectRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId()).isEmpty()) recs.add("Add project information to improve project readiness.");
        return new CareerDtos.ResumeCareerView(true, resume.getScore(), resume.getAtsScore(), alignment, limit(missing, 6), recs);
    }

    private CareerDtos.CodingCareerView codingView(Long userId, long solved, long attempted) {
        Integer success = attempted == 0 ? null : (int) Math.round(100.0 * solved / attempted);
        List<String> weak = new ArrayList<>();
        List<String> strong = new ArrayList<>();
        codingTopicProgressRepository.findByUserId(userId).forEach(t -> {
            if (t.getSolvedCount() == 0) weak.add(t.getTopic().name());
            if (t.getSolvedCount() >= 5) strong.add(t.getTopic().name());
        });
        String rec = solved < 10 ? "Solve beginner DSA problems until you reach 10 solved."
                : "Increase medium-level DSA practice.";
        return new CareerDtos.CodingCareerView(solved, attempted, success, limit(weak, 4), limit(strong, 4), rec);
    }

    private CareerDtos.InterviewCareerView interviewView(InterviewAnalyticsDTO analytics) {
        if (analytics == null || analytics.interviewCount() == 0) {
            return new CareerDtos.InterviewCareerView(false, null, null, null,
                    "Complete a mock interview to generate interview readiness.");
        }
        Map<String, Integer> dims = new LinkedHashMap<>();
        dims.put("Technical", analytics.technicalAverage());
        dims.put("Communication", analytics.communicationAverage());
        dims.put("Behavioral", analytics.behavioralAverage());
        dims.put("Coding", analytics.codingAverage());
        String weakest = dims.entrySet().stream().filter(e -> e.getValue() != null)
                .min(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(analytics.weakestTopic());
        return new CareerDtos.InterviewCareerView(true, analytics.averageScore(), analytics.latestScore(), weakest,
                weakest == null ? "Review your latest interview feedback." : "Practice " + weakest + " interview questions.");
    }

    private CareerDtos.ProjectCareerView projectView(Long userId, String targetRole) {
        PortfolioDtos.PortfolioSummary summary = portfolioService.summary(userId);
        return new CareerDtos.ProjectCareerView(summary.totalProjects(), summary.completedProjects(),
                summary.featuredProjects(), summary.portfolioCompleteness(), summary.topTechnologies(),
                portfolioService.roleGap(userId, targetRole));
    }

    private List<CareerDtos.OpportunityCareerView> opportunities(Long userId) {
        return opportunityRecommendationService.recommend(userId, 5).stream().map(r -> {
            var o = r.opportunity();
            OpportunityMatchDTO match = null;
            Optional<Opportunity> opportunity = opportunityRepository.findById(o.id());
            if (opportunity.isPresent()) {
                try {
                    match = opportunityMatchService.match(userId, opportunity.get());
                } catch (RuntimeException ignored) {
                    // Recommendation DTO already contains the transparent match score.
                }
            }
            List<String> missing = match == null ? List.of() : match.missingSkills();
            List<String> matching = match == null ? List.of() : match.matchingSkills();
            String rec = missing.isEmpty() ? "Good fit. Review details and apply if it matches your goals."
                    : "Review after strengthening " + display(missing.get(0)) + ".";
            return new CareerDtos.OpportunityCareerView(o.id(), o.title(), o.matchScore(), o.eligibilityStatus(),
                    matching.stream().map(CareerCopilotService::display).toList(),
                    missing.stream().map(CareerCopilotService::display).toList(),
                    rec, "/opportunity-details.html?id=" + o.id());
        }).toList();
    }

    private CareerDtos.ApplicationPipelineView pipeline(Long userId) {
        List<OpportunityApplication> apps = applicationRepository.findByUserIdOrderByAppliedAtDesc(userId);
        long applied = apps.stream().filter(a -> a.getStatus() == OpportunityApplication.Status.APPLIED).count();
        long shortlisted = apps.stream().filter(a -> a.getStatus() == OpportunityApplication.Status.SHORTLISTED).count();
        long interview = apps.stream().filter(a -> a.getStatus() == OpportunityApplication.Status.INTERVIEW).count();
        long selected = apps.stream().filter(a -> a.getStatus() == OpportunityApplication.Status.OFFERED).count();
        long rejected = apps.stream().filter(a -> a.getStatus() == OpportunityApplication.Status.REJECTED).count();
        long progressed = shortlisted + interview + selected;
        Integer conversion = apps.isEmpty() ? null : (int) Math.round(100.0 * progressed / apps.size());
        String next = interview > 0 ? "Complete a mock interview for active interview-stage applications."
                : apps.isEmpty() ? "Apply to one high-match opportunity when your profile is ready."
                : "Review active applications and prepare company-specific basics.";
        return new CareerDtos.ApplicationPipelineView(0, 0, applied, shortlisted, interview, selected, rejected, conversion, next);
    }

    private CareerDtos.NextActionView nextAction(CareerDtos.CareerReadinessView readiness,
                                                 CareerDtos.SkillGapView gap,
                                                 CareerDtos.ResumeCareerView resume,
                                                 CareerDtos.CodingCareerView coding,
                                                 CareerDtos.InterviewCareerView interview,
                                                 CareerDtos.ProjectCareerView projects,
                                                 CareerDtos.ApplicationPipelineView pipeline) {
        if (pipeline.interview() > 0) return action("Complete a mock interview", "An application is currently in INTERVIEW status.", "INTERVIEW", "/interview.html", "HIGH");
        if (!resume.available()) return action("Upload or build your resume", "Resume data is required for career readiness.", "RESUME", "/resume.html", "HIGH");
        if (resume.atsScore() != null && resume.atsScore() < 70) return action("Improve your resume project section", "Resume ATS score is below 70.", "RESUME", "/resume-analysis.html", "HIGH");
        if (coding.solved() < 10) return action("Solve 2 DSA problems", "Coding readiness is still building.", "CODING", "/coding.html", "HIGH");
        if (projects.completed() == 0) return action("Complete one portfolio project", "Project evidence is missing from your career profile.", "PROJECT", "/portfolio.html", "HIGH");
        if (projects.featured() < 2) return action("Feature your strongest projects", "Recruiter-facing portfolios should highlight 2-4 strong projects.", "PROJECT", "/portfolio.html", "MEDIUM");
        if (!interview.available() || (interview.averageScore() != null && interview.averageScore() < 70)) return action("Complete a mock interview", "Interview readiness needs more evidence.", "INTERVIEW", "/interview.html", "MEDIUM");
        if (!gap.missingSkills().isEmpty()) return action("Learn " + gap.missingSkills().get(0), "This target-role skill lacks evidence.", "ROADMAP", "/roadmap.html", "MEDIUM");
        return action("Review matched opportunities", "Your preparation data is sufficient to compare real opportunities.", "OPPORTUNITY", "/opportunities.html", "MEDIUM");
    }

    private static CareerDtos.NextActionView action(String title, String reason, String type, String route, String priority) {
        return new CareerDtos.NextActionView(title, reason, type, route, priority);
    }

    private static CareerDtos.ReadinessState state(Integer overall, List<CareerDtos.ReadinessDimension> dims) {
        if (overall == null) return CareerDtos.ReadinessState.NOT_READY;
        if (overall >= 80 && dims.stream().filter(d -> d.score() != null).allMatch(d -> d.score() >= 65)) return CareerDtos.ReadinessState.READY;
        if (overall >= 70) return CareerDtos.ReadinessState.NEAR_READY;
        return CareerDtos.ReadinessState.BUILDING;
    }

    private static int scoreProfile(StudentProfile p) {
        int score = 0;
        if (!blank(p.getCareerGoal())) score += 25;
        if (!blank(p.getBranch())) score += 20;
        if (p.getSemester() != null) score += 20;
        if (p.getSkills() != null && !p.getSkills().isEmpty()) score += 25;
        if (!blank(p.getDreamCompany())) score += 10;
        return score;
    }

    private static int scoreSolved(long solved) {
        return (int) Math.min(100, solved * 5);
    }

    private static String targetRole(StudentProfile profile) {
        if (profile == null || blank(profile.getCareerGoal())) return "Not configured";
        return profile.getCareerGoal().trim();
    }

    private static Set<String> targetSkills(String targetRole) {
        String role = normalize(targetRole);
        LinkedHashSet<String> skills = new LinkedHashSet<>();
        if (role.contains("backend")) Collections.addAll(skills, "java", "sql", "spring boot", "rest api", "testing", "dsa");
        else if (role.contains("frontend")) Collections.addAll(skills, "javascript", "react", "html", "css", "testing");
        else if (role.contains("data")) Collections.addAll(skills, "sql", "python", "statistics", "data analysis");
        else if (role.contains("ai") || role.contains("ml")) Collections.addAll(skills, "python", "machine learning", "statistics", "sql");
        else Collections.addAll(skills, "dsa", "communication", "projects", "resume");
        return skills;
    }

    private Set<String> opportunityRequiredSkills(Long userId, int limit) {
        LinkedHashSet<String> skills = new LinkedHashSet<>();
        opportunityRecommendationService.recommend(userId, limit).forEach(r -> {
            if (r.opportunity().requiredSkills() != null) r.opportunity().requiredSkills().forEach(s -> skills.add(normalize(s)));
        });
        return skills;
    }

    private static CareerDtos.SkillConfidence confidence(int score, List<String> sources) {
        if (score >= 75 || sources.size() >= 3) return CareerDtos.SkillConfidence.HIGH;
        if (score >= 45 || sources.size() >= 2) return CareerDtos.SkillConfidence.MEDIUM;
        if (!sources.isEmpty()) return CareerDtos.SkillConfidence.LOW;
        return CareerDtos.SkillConfidence.UNKNOWN;
    }

    private static List<CareerDtos.NextActionView> actions(CareerDtos.CareerResponse c) {
        return List.of(c.nextBestAction(),
                action("Open roadmap", "Use roadmap tasks for target-role skill development.", "ROADMAP", "/roadmap.html", "MEDIUM"),
                action("Improve resume", "Resume evidence improves opportunity matching.", "RESUME", "/resume.html", "MEDIUM"));
    }

    private static String careerSystemPrompt() {
        return "You are the StudentOS-AI Career Copilot. Use only supplied student data. Do not invent metrics, opportunities, company requirements, achievements, or database access. Keep advice concise and actionable.";
    }

    private static String careerUserPrompt(CareerDtos.CareerResponse c, String question) {
        return """
                Student career context:
                Target role: %s
                Dream company: %s
                Skills: %s
                Readiness: %s (%s)
                Weakest area: %s
                Missing skills: %s
                Resume ATS: %s
                Coding solved: %d
                Interview average: %s
                Next action: %s

                Question: %s
                """.formatted(c.profile().targetRole(), c.profile().dreamCompany(), c.profile().skills(),
                c.readiness().overall(), c.readiness().state(), c.readiness().weakestArea(),
                c.skillGap().missingSkills(), c.resume().atsScore(), c.coding().solved(),
                c.interview().averageScore(), c.nextBestAction().title(), question);
    }

    private static List<String> normalize(List<String> values) {
        if (values == null) return List.of();
        return values.stream().filter(v -> v != null && !v.isBlank()).map(CareerCopilotService::normalize).distinct().toList();
    }

    private static List<String> normalizeDisplay(List<String> values) {
        if (values == null) return List.of();
        return values.stream().filter(v -> v != null && !v.isBlank()).map(String::trim).distinct().toList();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).trim();
    }

    private static String display(String value) {
        if (value == null || value.isBlank()) return "";
        String[] parts = value.trim().split("\\s+");
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].equalsIgnoreCase("sql")
                    || parts[i].equalsIgnoreCase("dsa")
                    || parts[i].equalsIgnoreCase("api")
                    || parts[i].equalsIgnoreCase("rest")) {
                parts[i] = parts[i].toUpperCase(Locale.ROOT);
            }
            else parts[i] = Character.toUpperCase(parts[i].charAt(0)) + parts[i].substring(1);
        }
        return String.join(" ", parts);
    }

    private static <T> List<T> limit(List<T> values, int max) {
        if (values == null || values.size() <= max) return values == null ? List.of() : values;
        return values.subList(0, max);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
