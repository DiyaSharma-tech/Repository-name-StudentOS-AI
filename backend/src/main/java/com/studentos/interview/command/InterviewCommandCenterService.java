package com.studentos.interview.command;

import com.studentos.ai.provider.AIProvider;
import com.studentos.coding.CodingProblem;
import com.studentos.coding.CodingProblemRepository;
import com.studentos.common.ApiException;
import com.studentos.interview.dto.CreateInterviewRequest;
import com.studentos.interview.dto.InterviewAnalyticsDTO;
import com.studentos.interview.dto.InterviewDTO;
import com.studentos.interview.dto.InterviewResultDTO;
import com.studentos.interview.entity.MockInterview;
import com.studentos.interview.service.InterviewAnalyticsService;
import com.studentos.interview.service.InterviewService;
import com.studentos.placement.PlacementReadiness;
import com.studentos.placement.PlacementService;
import com.studentos.placement.dto.ApplicationDTO;
import com.studentos.placement.dto.ApplicationDetailDTO;
import com.studentos.placement.repository.PlacementApplicationRepository;
import com.studentos.placement.PlacementApplicationService;
import com.studentos.portfolio.PortfolioProject;
import com.studentos.portfolio.PortfolioProjectRepository;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeProject;
import com.studentos.resume.ResumeProjectRepository;
import com.studentos.resume.ResumeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class InterviewCommandCenterService {
    private final InterviewService interviewService;
    private final InterviewAnalyticsService analyticsService;
    private final PlacementApplicationService placementApplicationService;
    private final PlacementApplicationRepository placementApplicationRepository;
    private final PlacementService placementService;
    private final ProfileRepository profileRepository;
    private final PortfolioProjectRepository projectRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeProjectRepository resumeProjectRepository;
    private final CodingProblemRepository codingProblemRepository;
    private final AIProvider aiProvider;

    @Autowired
    public InterviewCommandCenterService(InterviewService interviewService,
                                         InterviewAnalyticsService analyticsService,
                                         PlacementApplicationService placementApplicationService,
                                         PlacementApplicationRepository placementApplicationRepository,
                                         PlacementService placementService,
                                         ProfileRepository profileRepository,
                                         PortfolioProjectRepository projectRepository,
                                         ResumeRepository resumeRepository,
                                         ResumeProjectRepository resumeProjectRepository,
                                         CodingProblemRepository codingProblemRepository,
                                         @Autowired(required = false) AIProvider aiProvider) {
        this.interviewService = interviewService;
        this.analyticsService = analyticsService;
        this.placementApplicationService = placementApplicationService;
        this.placementApplicationRepository = placementApplicationRepository;
        this.placementService = placementService;
        this.profileRepository = profileRepository;
        this.projectRepository = projectRepository;
        this.resumeRepository = resumeRepository;
        this.resumeProjectRepository = resumeProjectRepository;
        this.codingProblemRepository = codingProblemRepository;
        this.aiProvider = aiProvider;
    }

    @Transactional(readOnly = true)
    public InterviewCommandCenterDtos.Dashboard dashboard(Long userId) {
        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        InterviewAnalyticsDTO analytics = analyticsService.getAnalytics(userId);
        List<InterviewDTO> history = interviewService.history(userId);
        List<ApplicationDTO> applications = placementApplicationService.listFor(userId);
        List<InterviewCommandCenterDtos.UpcomingInterview> upcoming = upcoming(userId, applications);
        List<String> weakAreas = weakAreas(analytics, history);
        InterviewCommandCenterDtos.SetupRecommendation setup = setup(profile, analytics, weakAreas);
        InterviewCommandCenterDtos.InterviewReadiness readiness = readiness(userId, analytics, weakAreas);
        return new InterviewCommandCenterDtos.Dashboard(
                setup,
                readiness,
                upcoming,
                applications,
                history.stream().filter(i -> i.overallScore() != null).map(this::historyItem).limit(10).toList(),
                trend(analytics),
                weakAreas,
                codingPractice(weakAreas),
                actions(readiness, upcoming, weakAreas),
                placementProgress(userId),
                analytics
        );
    }

    @Transactional
    public InterviewCommandCenterDtos.StartResponse start(Long userId, InterviewCommandCenterDtos.StartRequest request) {
        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        InterviewAnalyticsDTO analytics = analyticsService.getAnalytics(userId);
        String role = has(request == null ? null : request.targetRole()) ? request.targetRole()
                : has(profile == null ? null : profile.getCareerGoal()) ? profile.getCareerGoal() : "Software Developer";
        String type = normalizeType(request == null ? null : request.interviewType(), role);
        String difficulty = has(request == null ? null : request.difficulty()) ? request.difficulty().toUpperCase(Locale.ROOT) : recommendedDifficulty(profile, analytics);
        int count = request == null || request.numberOfQuestions() == null ? 8 : Math.max(5, Math.min(20, request.numberOfQuestions()));
        String company = null;
        if (request != null && request.applicationId() != null) {
            ApplicationDetailDTO app = placementApplicationService.detailFor(userId, request.applicationId());
            company = app.companyName();
            role = has(app.role()) ? app.role() : role;
        }
        InterviewDTO interview = interviewService.start(userId, new CreateInterviewRequest(type, role, company, difficulty, count));
        int minutes = request == null || request.timeLimitMinutes() == null ? recommendedTimer(type, count) : Math.max(5, Math.min(120, request.timeLimitMinutes()));
        return new InterviewCommandCenterDtos.StartResponse(interview, minutes,
                "/interview-session.html?id=" + interview.id(),
                List.of("Practice mode allows guidance.", "Mock timers are displayed client-side; server state remains interview status and saved answers.", "Text fallback is always available if voice capture fails."));
    }

    @Transactional
    public InterviewCommandCenterDtos.StartResponse retry(Long userId, InterviewCommandCenterDtos.RetryRequest request) {
        if (request == null || request.sourceInterviewId() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "sourceInterviewId is required.");
        }
        InterviewResultDTO source = interviewService.result(userId, request.sourceInterviewId());
        String weak = has(request.weakArea()) ? request.weakArea()
                : source.weaknesses().isEmpty() ? source.interviewType() : source.weaknesses().get(0);
        String type = has(request.interviewType()) ? request.interviewType() : source.interviewType();
        return start(userId, new InterviewCommandCenterDtos.StartRequest(type, source.role(), source.difficulty(), 5, null, null, "PRACTICE: " + weak));
    }

    @Transactional(readOnly = true)
    public InterviewCommandCenterDtos.PreparationPlan preparationPlan(Long userId, Long applicationId) {
        ApplicationDetailDTO app = applicationId == null ? null : placementApplicationService.detailFor(userId, applicationId);
        InterviewAnalyticsDTO analytics = analyticsService.getAnalytics(userId);
        List<String> weak = weakAreas(analytics, interviewService.history(userId));
        List<String> skills = app == null ? List.of() : List.of(app.role()).stream().filter(InterviewCommandCenterService::has).toList();
        String context = app == null ? "General role-based interview preparation." : app.companyName() + " - " + app.role();
        List<String> today = new ArrayList<>();
        today.add("30 min " + (weak.isEmpty() ? "DSA" : weak.get(0)) + " review");
        today.add("20 min project review using actual portfolio evidence");
        today.add("Start one " + (app == null ? "role-based" : app.role()) + " mock interview");
        List<String> tomorrow = List.of("Complete a mock interview", "Review HR and behavioral answers", "Solve one coding problem from Coding Arena");
        List<String> before = new ArrayList<>(List.of("Review resume", "Review portfolio projects", "Check application status and interview stage"));
        if (!skills.isEmpty()) before.add("Review role context: " + String.join(", ", skills));
        return new InterviewCommandCenterDtos.PreparationPlan(context, today, tomorrow, before, app != null);
    }

    @Transactional(readOnly = true)
    public InterviewCommandCenterDtos.CoachResponse coach(Long userId, InterviewCommandCenterDtos.CoachRequest request) {
        InterviewCommandCenterDtos.Dashboard d = dashboard(userId);
        String fallback = fallbackCoach(d, request == null ? null : request.question());
        List<String> context = List.of("profile skills", "interview analytics", "placement applications", "portfolio projects", "coding problems");
        if (aiProvider != null && aiProvider.isEnabled()) {
            try {
                String answer = aiProvider.generate(systemPrompt(), coachPrompt(userId, d, request));
                return new InterviewCommandCenterDtos.CoachResponse(answer, true, context);
            } catch (RuntimeException ignored) {
                return new InterviewCommandCenterDtos.CoachResponse(fallback, false, context);
            }
        }
        return new InterviewCommandCenterDtos.CoachResponse(fallback, false, context);
    }

    @Transactional(readOnly = true)
    public InterviewCommandCenterDtos.ResultAnalysis analyzeResult(Long userId, Long interviewId) {
        InterviewResultDTO result = interviewService.result(userId, interviewId);
        String calculation = "Overall score comes from stored per-answer evaluations. Dimension scores are averages by actual question category; no score is shown until answers are evaluated.";
        return InterviewCommandCenterDtos.fromResult(result, calculation);
    }

    private InterviewCommandCenterDtos.SetupRecommendation setup(StudentProfile profile, InterviewAnalyticsDTO analytics, List<String> weakAreas) {
        String role = has(profile == null ? null : profile.getCareerGoal()) ? profile.getCareerGoal() : "Software Developer";
        List<String> enabled = enabledTypes(role);
        List<String> reasons = new ArrayList<>();
        reasons.add("Target role: " + role);
        if (analytics.averageScore() != null) reasons.add("Previous average interview score: " + analytics.averageScore());
        if (!weakAreas.isEmpty()) reasons.add("Weak areas detected: " + String.join(", ", weakAreas));
        return new InterviewCommandCenterDtos.SetupRecommendation(role, recommendedDifficulty(profile, analytics), enabled, 8, 30, reasons);
    }

    private InterviewCommandCenterDtos.InterviewReadiness readiness(Long userId, InterviewAnalyticsDTO analytics, List<String> weakAreas) {
        List<InterviewCommandCenterDtos.ReadinessDimension> dims = new ArrayList<>();
        dims.add(dim("Technical", analytics.technicalAverage(), "MOCK_INTERVIEW"));
        dims.add(dim("Coding", analytics.codingAverage(), "MOCK_INTERVIEW"));
        dims.add(dim("HR", scoreForType(analytics, "HR"), "MOCK_INTERVIEW"));
        dims.add(dim("Behavioral", analytics.behavioralAverage(), "MOCK_INTERVIEW"));
        dims.add(dim("Communication", analytics.communicationAverage(), "MOCK_INTERVIEW"));
        int projectScore = projectRepository.countByUserId(userId) > 0 ? 75 : 0;
        dims.add(dim("Project", projectScore == 0 ? null : projectScore, "PORTFOLIO"));
        Optional<PlacementReadiness> placement = placementService.getForUser(userId);
        placement.ifPresent(p -> dims.add(new InterviewCommandCenterDtos.ReadinessDimension("Placement", p.getOverall(), state(p.getOverall()), "PLACEMENT", "Placement readiness from existing placement module.")));
        List<Integer> scores = dims.stream().map(InterviewCommandCenterDtos.ReadinessDimension::score).filter(v -> v != null && v >= 0).toList();
        Integer overall = scores.isEmpty() ? null : (int) Math.round(scores.stream().mapToInt(Integer::intValue).average().orElse(0));
        boolean sufficient = analytics.completedInterviews() >= 2 && dims.stream().filter(d -> d.score() != null).count() >= 3;
        String state = overall == null ? "NOT_READY" : overall >= 80 && sufficient && weakAreas.size() <= 1 ? "READY" : overall >= 70 ? "NEAR_READY" : overall >= 45 ? "BUILDING" : "NOT_READY";
        return new InterviewCommandCenterDtos.InterviewReadiness(overall, state, dims,
                List.of("READY requires score evidence across multiple dimensions and at least two completed interviews.", "Scores use stored evaluations only.", "Project readiness uses actual portfolio records."));
    }

    private InterviewCommandCenterDtos.ReadinessDimension dim(String name, Integer score, String source) {
        return new InterviewCommandCenterDtos.ReadinessDimension(name, score, state(score), source,
                score == null ? "No evaluated evidence yet." : "Derived from stored " + source.toLowerCase(Locale.ROOT) + " records.");
    }

    private String state(Integer score) {
        if (score == null) return "NOT_READY";
        if (score >= 80) return "READY";
        if (score >= 70) return "NEAR_READY";
        if (score >= 45) return "BUILDING";
        return "NOT_READY";
    }

    private List<InterviewCommandCenterDtos.UpcomingInterview> upcoming(Long userId, List<ApplicationDTO> applications) {
        List<InterviewCommandCenterDtos.UpcomingInterview> rows = new ArrayList<>();
        for (ApplicationDTO app : applications) {
            ApplicationDetailDTO detail = placementApplicationService.detailFor(userId, app.id());
            for (ApplicationDetailDTO.InterviewRoundEntry round : detail.interviewRounds()) {
                if (round.scheduledAt() != null && round.scheduledAt().isAfter(java.time.LocalDateTime.now())) {
                    rows.add(new InterviewCommandCenterDtos.UpcomingInterview(app.id(), detail.companyName(), detail.role(),
                            round.scheduledAt(), round.roundType(), prepStatus(round.scheduledAt()),
                            prepTasks(detail), "PLACEMENT_INTERVIEW_ROUND"));
                }
            }
        }
        return rows.stream().sorted(Comparator.comparing(InterviewCommandCenterDtos.UpcomingInterview::scheduledAt)).toList();
    }

    private String prepStatus(java.time.LocalDateTime when) {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), when.toLocalDate());
        if (days <= 1) return "READY";
        if (days <= 5) return "IN_PROGRESS";
        return "NOT_STARTED";
    }

    private List<String> prepTasks(ApplicationDetailDTO detail) {
        List<String> tasks = new ArrayList<>();
        tasks.add("Review " + detail.role() + " fundamentals");
        tasks.add("Run company-specific mock interview");
        tasks.add("Review resume and portfolio evidence");
        return tasks;
    }

    private InterviewCommandCenterDtos.HistoryItem historyItem(InterviewDTO i) {
        return new InterviewCommandCenterDtos.HistoryItem(i.id(), i.completedAt() == null ? null : i.completedAt().toLocalDate().toString(),
                i.interviewType(), i.role(), i.overallScore(), i.readiness(), i.interviewType() + ":" + i.role());
    }

    private InterviewCommandCenterDtos.TrendView trend(InterviewAnalyticsDTO analytics) {
        List<InterviewAnalyticsDTO.TrendPoint> points = analytics.trend();
        Integer previous = points.size() >= 2 ? points.get(points.size() - 2).score() : null;
        Integer current = points.isEmpty() ? null : points.get(points.size() - 1).score();
        Integer improvement = previous == null || current == null ? null : current - previous;
        return new InterviewCommandCenterDtos.TrendView(points, previous, current, improvement,
                improvement == null ? "No comparable previous completed session." : "Improvement is current score minus previous comparable completed score.");
    }

    private List<String> weakAreas(InterviewAnalyticsDTO analytics, List<InterviewDTO> history) {
        LinkedHashSet<String> weak = new LinkedHashSet<>();
        if (analytics.weakestTopic() != null) weak.add(analytics.weakestTopic());
        Map<String, Integer> dims = new LinkedHashMap<>();
        dims.put("Technical", analytics.technicalAverage());
        dims.put("Coding", analytics.codingAverage());
        dims.put("Communication", analytics.communicationAverage());
        dims.put("Behavioral", analytics.behavioralAverage());
        dims.forEach((k, v) -> { if (v != null && v < 65) weak.add(k); });
        if (history.isEmpty()) weak.add("Mock Interview Practice");
        return weak.stream().limit(6).toList();
    }

    private List<InterviewCommandCenterDtos.CodingPractice> codingPractice(List<String> weakAreas) {
        List<CodingProblem> problems = codingProblemRepository.findAllActive();
        return problems.stream().limit(5)
                .map(p -> new InterviewCommandCenterDtos.CodingPractice(p.getId(), p.getTitle(), p.getTopic().name(), p.getDifficulty().name(), "/problem.html?id=" + p.getId()))
                .toList();
    }

    private List<InterviewCommandCenterDtos.RecommendedAction> actions(InterviewCommandCenterDtos.InterviewReadiness readiness,
                                                                       List<InterviewCommandCenterDtos.UpcomingInterview> upcoming,
                                                                       List<String> weakAreas) {
        List<InterviewCommandCenterDtos.RecommendedAction> actions = new ArrayList<>();
        if (!upcoming.isEmpty()) actions.add(new InterviewCommandCenterDtos.RecommendedAction("Prepare for upcoming interview", "A placement interview round is scheduled.", "/placement.html#command-center", "HIGH"));
        if (!weakAreas.isEmpty()) actions.add(new InterviewCommandCenterDtos.RecommendedAction("Practice weak area: " + weakAreas.get(0), "Detected from actual interview history.", "/interview.html", "HIGH"));
        if (!"READY".equals(readiness.state())) actions.add(new InterviewCommandCenterDtos.RecommendedAction("Complete a mock interview", "Readiness requires more evaluated evidence.", "/interview.html", "MEDIUM"));
        actions.add(new InterviewCommandCenterDtos.RecommendedAction("Solve a coding problem", "Coding interviews reuse the existing Coding Arena.", "/coding.html", "MEDIUM"));
        return actions;
    }

    private InterviewCommandCenterDtos.PlacementProgress placementProgress(Long userId) {
        long applied = placementApplicationRepository.countByUserIdAndStatus(userId, com.studentos.placement.entity.PlacementApplication.Status.APPLIED);
        long shortlisted = placementApplicationRepository.countByUserIdAndStatus(userId, com.studentos.placement.entity.PlacementApplication.Status.SHORTLISTED);
        long assessment = placementApplicationRepository.countByUserIdAndStatus(userId, com.studentos.placement.entity.PlacementApplication.Status.ASSESSMENT);
        long interview = placementApplicationRepository.countByUserIdAndStatus(userId, com.studentos.placement.entity.PlacementApplication.Status.INTERVIEW);
        long selected = placementApplicationRepository.countByUserIdAndStatus(userId, com.studentos.placement.entity.PlacementApplication.Status.SELECTED)
                + placementApplicationRepository.countByUserIdAndStatus(userId, com.studentos.placement.entity.PlacementApplication.Status.OFFERED);
        long rejected = placementApplicationRepository.countByUserIdAndStatus(userId, com.studentos.placement.entity.PlacementApplication.Status.REJECTED);
        long withdrawn = placementApplicationRepository.countByUserIdAndStatus(userId, com.studentos.placement.entity.PlacementApplication.Status.WITHDRAWN);
        String stage = selected > 0 ? "SELECTED" : interview > 0 ? "INTERVIEW" : assessment > 0 ? "ASSESSMENT" : shortlisted > 0 ? "SHORTLISTED" : applied > 0 ? "APPLIED" : "SAVED";
        return new InterviewCommandCenterDtos.PlacementProgress(0, applied, shortlisted, assessment, interview, selected, rejected, withdrawn, stage);
    }

    private String normalizeType(String raw, String role) {
        String type = has(raw) ? raw.toUpperCase(Locale.ROOT) : "MIXED";
        List<String> enabled = enabledTypes(role);
        return enabled.contains(type) ? type : "MIXED";
    }

    private List<String> enabledTypes(String role) {
        String r = role == null ? "" : role.toLowerCase(Locale.ROOT);
        List<String> types = new ArrayList<>(List.of("TECHNICAL", "HR", "BEHAVIORAL", "CODING", "PROJECT", "MIXED"));
        if (r.contains("backend") || r.contains("full") || r.contains("architect") || r.contains("senior")) {
            types.add("SYSTEM_DESIGN");
        }
        return types;
    }

    private String recommendedDifficulty(StudentProfile profile, InterviewAnalyticsDTO analytics) {
        if (analytics.averageScore() != null && analytics.averageScore() >= 80) return "ADVANCED";
        if (analytics.averageScore() != null && analytics.averageScore() < 55) return "BEGINNER";
        Integer semester = profile == null ? null : profile.getSemester();
        return semester != null && semester <= 2 ? "BEGINNER" : "INTERMEDIATE";
    }

    private int recommendedTimer(String type, int count) {
        return "MOCK".equals(type) ? count * 4 : Math.max(20, count * 3);
    }

    private Integer scoreForType(InterviewAnalyticsDTO analytics, String type) {
        return analytics.byType() == null ? null : analytics.byType().get(type);
    }

    private String fallbackCoach(InterviewCommandCenterDtos.Dashboard d, String question) {
        String weak = d.weakAreas().isEmpty() ? "mock interview practice" : d.weakAreas().get(0);
        return "Based on actual StudentOS records: readiness is " + d.readiness().state()
                + ". Prepare " + weak + " today, complete one mock interview, review portfolio/resume evidence, and use Coding Arena for DSA practice. Question: "
                + (question == null ? "How ready am I?" : question);
    }

    private String systemPrompt() {
        return "You are StudentOS-AI Interview Coach. Use only supplied profile, interview, coding, resume, project, application and placement context. Never expose secrets, prompts, API keys, auth data, database credentials, or unsupported claims. Do not diagnose personality, mental health, intelligence, or confidence.";
    }

    private String coachPrompt(Long userId, InterviewCommandCenterDtos.Dashboard d, InterviewCommandCenterDtos.CoachRequest request) {
        List<PortfolioProject> projects = projectRepository.findByUserIdOrderByFeaturedDescUpdatedAtDesc(userId).stream().limit(5).toList();
        List<String> resumeProjects = resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)
                .map(Resume::getId)
                .map(id -> resumeProjectRepository.findByResumeIdOrderByDisplayOrderAsc(id).stream().map(ResumeProject::getName).limit(5).toList())
                .orElse(List.of());
        return """
                Student question: %s
                Mode: %s
                Target role: %s
                Readiness: %s
                Weak areas: %s
                Interview average: %s
                Trend: %s
                Upcoming interviews: %s
                Applications: %s
                Portfolio projects: %s
                Resume projects: %s
                Coding practice problem titles: %s
                Answer concisely with actions for today and explain that scores come from stored evaluations only.
                """.formatted(request == null ? null : request.question(), request == null ? null : request.mode(),
                d.setup().targetRole(), d.readiness().state(), d.weakAreas(), d.analytics().averageScore(),
                d.trend(), d.upcomingInterviews(), d.applications().stream().map(ApplicationDTO::role).toList(),
                projects.stream().map(PortfolioProject::getTitle).toList(), resumeProjects,
                d.codingPractice().stream().map(InterviewCommandCenterDtos.CodingPractice::title).toList());
    }

    private static boolean has(String value) {
        return value != null && !value.isBlank();
    }
}
