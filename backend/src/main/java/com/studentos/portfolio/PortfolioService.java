package com.studentos.portfolio;

import com.studentos.ai.provider.AIProvider;
import com.studentos.common.ApiException;
import com.studentos.notification.EventNotificationService;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.xp.XpService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PortfolioService {

    private final PortfolioProjectRepository repository;
    private final ProfileRepository profileRepository;
    private final GitHubMetadataClient githubClient;
    private final EventNotificationService notifications;
    private final XpService xpService;
    private final AIProvider aiProvider;

    @Autowired
    public PortfolioService(PortfolioProjectRepository repository,
                            ProfileRepository profileRepository,
                            GitHubMetadataClient githubClient,
                            EventNotificationService notifications,
                            XpService xpService,
                            @Autowired(required = false) AIProvider aiProvider) {
        this.repository = repository;
        this.profileRepository = profileRepository;
        this.githubClient = githubClient;
        this.notifications = notifications;
        this.xpService = xpService;
        this.aiProvider = aiProvider;
    }

    @Transactional(readOnly = true)
    public PortfolioDtos.PortfolioResponse list(Long userId, String q, String technology,
                                                PortfolioProject.Category category,
                                                PortfolioProject.Status status) {
        List<PortfolioProject> projects = repository.findByUserIdOrderByFeaturedDescUpdatedAtDesc(userId).stream()
                .filter(p -> matches(p, q, technology, category, status))
                .toList();
        return new PortfolioDtos.PortfolioResponse(summary(userId), projects.stream().map(this::view).toList());
    }

    @Transactional(readOnly = true)
    public PortfolioDtos.ProjectView get(Long userId, Long projectId) {
        return view(loadOwned(userId, projectId));
    }

    @Transactional
    public PortfolioDtos.ProjectView create(Long userId, PortfolioDtos.ProjectRequest request) {
        PortfolioProject project = new PortfolioProject();
        project.setUserId(userId);
        apply(project, request);
        project = repository.save(project);
        notifications.projectCreated(userId, project.getId(), project.getTitle());
        if (project.getStatus() == PortfolioProject.Status.COMPLETED) {
            xpService.awardProjectCompleted(userId, project.getId());
        }
        return view(project);
    }

    @Transactional
    public PortfolioDtos.ProjectView update(Long userId, Long projectId, PortfolioDtos.ProjectRequest request) {
        PortfolioProject project = loadOwned(userId, projectId);
        PortfolioProject.Status previous = project.getStatus();
        apply(project, request);
        project = repository.save(project);
        if (previous != PortfolioProject.Status.COMPLETED && project.getStatus() == PortfolioProject.Status.COMPLETED) {
            xpService.awardProjectCompleted(userId, project.getId());
            notifications.projectCompleted(userId, project.getId(), project.getTitle());
        }
        return view(project);
    }

    @Transactional
    public void delete(Long userId, Long projectId) {
        repository.delete(loadOwned(userId, projectId));
    }

    @Transactional
    public PortfolioDtos.ProjectView setFeatured(Long userId, Long projectId, boolean featured) {
        PortfolioProject project = loadOwned(userId, projectId);
        project.setFeatured(featured);
        if (featured) {
            notifications.projectFeatured(userId, project.getId(), project.getTitle());
        }
        return view(repository.save(project));
    }

    @Transactional
    public PortfolioDtos.ProjectView archive(Long userId, Long projectId) {
        PortfolioProject project = loadOwned(userId, projectId);
        project.setStatus(PortfolioProject.Status.ARCHIVED);
        return view(repository.save(project));
    }

    @Transactional
    public PortfolioDtos.ProjectView analyze(Long userId, Long projectId) {
        PortfolioProject project = loadOwned(userId, projectId);
        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        String analysis = deterministicAnalysis(project, profile);
        boolean aiUsed = false;
        if (aiProvider != null && aiProvider.isEnabled()) {
            try {
                analysis = aiProvider.generate(aiSystemPrompt(), aiProjectPrompt(project, profile, analysis));
                aiUsed = true;
            } catch (RuntimeException ignored) {
                aiUsed = false;
            }
        }
        project.setLastAnalysis(analysis);
        project.setLastAnalyzedAt(LocalDateTime.now());
        repository.save(project);
        return view(project);
    }

    @Transactional(readOnly = true)
    public PortfolioDtos.AnalyzeResponse analysisResponse(Long userId, Long projectId) {
        PortfolioProject project = loadOwned(userId, projectId);
        if (project.getLastAnalysis() == null) {
            return toAnalysisResponse(deterministicAnalysis(project, profileRepository.findByUserId(userId).orElse(null)), false);
        }
        return toAnalysisResponse(project.getLastAnalysis(), false);
    }

    @Transactional
    public PortfolioDtos.ProjectView importRepository(Long userId, String githubUrl) {
        GitHubMetadataClient.RepoRef ref = GitHubMetadataClient.parseGitHubRepoUrl(githubUrl)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "GitHub URL must be a public github.com repository URL."));
        Optional<PortfolioProject> existing = repository.findByUserIdAndGithubOwnerIgnoreCaseAndGithubRepoIgnoreCase(userId, ref.owner(), ref.repo());
        if (existing.isPresent()) {
            return refresh(userId, existing.get().getId());
        }
        GitHubMetadataClient.RepositoryMetadata metadata = githubClient.fetchPublicRepository(ref.owner(), ref.repo())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "GitHub repository was not found or is not public."));
        PortfolioProject project = new PortfolioProject();
        project.setUserId(userId);
        project.setTitle(metadata.name());
        project.setDescription(trim(metadata.description(), 4000));
        project.setGithubUrl(metadata.htmlUrl());
        project.setTechnologies(normalizeTechnologies(metadata.technologyHints()));
        project.setCategory(inferCategory(project.getTechnologies()));
        project.setStatus(PortfolioProject.Status.IN_PROGRESS);
        applyMetadata(project, metadata);
        project = repository.save(project);
        notifications.projectImported(userId, project.getId(), project.getTitle());
        return view(project);
    }

    @Transactional
    public PortfolioDtos.ProjectView refresh(Long userId, Long projectId) {
        PortfolioProject project = loadOwned(userId, projectId);
        if (project.getGithubOwner() == null || project.getGithubRepo() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Project is not linked to a GitHub repository.");
        }
        GitHubMetadataClient.RepositoryMetadata metadata = githubClient.fetchPublicRepository(project.getGithubOwner(), project.getGithubRepo())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "GitHub repository was not found or is not public."));
        applyMetadata(project, metadata);
        if (project.getGithubUrl() == null) {
            project.setGithubUrl(metadata.htmlUrl());
        }
        if ((project.getDescription() == null || project.getDescription().isBlank()) && metadata.description() != null) {
            project.setDescription(trim(metadata.description(), 4000));
        }
        project.setTechnologies(merge(project.getTechnologies(), metadata.technologyHints()));
        return view(repository.save(project));
    }

    @Transactional(readOnly = true)
    public List<PortfolioDtos.RepositoryView> repositories(Long userId) {
        String username = githubUsername(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Add a GitHub profile URL in AI Identity to list public repositories."));
        return githubClient.fetchPublicRepositories(username, 30).stream()
                .map(this::repoView)
                .toList();
    }

    @Transactional(readOnly = true)
    public PortfolioDtos.GitHubStatus githubStatus(Long userId) {
        Optional<String> username = githubUsername(userId);
        if (username.isEmpty()) {
            return new PortfolioDtos.GitHubStatus(false, null, null, repository.countByUserIdAndGithubUrlIsNotNull(userId),
                    githubClient.isAuthenticatedApiEnabled(),
                    githubClient.isAuthenticatedApiEnabled()
                            ? "Authenticated GitHub API access is configured. Add a GitHub profile URL in AI Identity to list repositories."
                            : "Connect GitHub by adding your public GitHub profile URL in AI Identity.");
        }
        return new PortfolioDtos.GitHubStatus(true, username.get(), "https://github.com/" + username.get(),
                repository.countByUserIdAndGithubUrlIsNotNull(userId),
                githubClient.isAuthenticatedApiEnabled(),
                githubClient.isAuthenticatedApiEnabled()
                        ? "GitHub profile detected; metadata requests use configured authenticated API access."
                        : "Public GitHub profile detected from AI Identity.");
    }

    @Transactional(readOnly = true)
    public PortfolioDtos.ProjectIdeasResponse ideas(Long userId, String prompt) {
        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        PortfolioDtos.PortfolioSummary s = summary(userId);
        List<PortfolioDtos.ProjectIdea> fallback = fallbackIdeas(profile, s);
        if (aiProvider != null && aiProvider.isEnabled()) {
            try {
                String answer = aiProvider.generate(aiSystemPrompt(), """
                        Generate 3 project ideas. Label them as suggestions, not existing work.
                        Target role: %s
                        Current skills: %s
                        Existing top technologies: %s
                        User request: %s
                        Return concise plain text.
                        """.formatted(profile == null ? null : profile.getCareerGoal(),
                        profile == null ? List.of() : profile.getSkills(), s.topTechnologies(), prompt));
                return new PortfolioDtos.ProjectIdeasResponse(true, List.of(new PortfolioDtos.ProjectIdea(
                        "AI-generated suggestions", answer, List.of(), List.of(), List.of(),
                        "INTERMEDIATE", "Varies", "Based on your current profile and portfolio gaps.")));
            } catch (RuntimeException ignored) {
                return new PortfolioDtos.ProjectIdeasResponse(false, fallback);
            }
        }
        return new PortfolioDtos.ProjectIdeasResponse(false, fallback);
    }

    @Transactional(readOnly = true)
    public PortfolioDtos.PortfolioSummary summary(Long userId) {
        List<PortfolioProject> projects = repository.findByUserIdOrderByFeaturedDescUpdatedAtDesc(userId);
        long completed = projects.stream().filter(p -> p.getStatus() == PortfolioProject.Status.COMPLETED).count();
        long inProgress = projects.stream().filter(p -> p.getStatus() == PortfolioProject.Status.IN_PROGRESS).count();
        long featured = projects.stream().filter(PortfolioProject::isFeatured).count();
        long github = projects.stream().filter(p -> p.getGithubUrl() != null && !p.getGithubUrl().isBlank()).count();
        long live = projects.stream().filter(p -> p.getLiveUrl() != null && !p.getLiveUrl().isBlank()).count();
        Map<String, Long> byCategory = projects.stream().collect(Collectors.groupingBy(p -> p.getCategory().name(), LinkedHashMap::new, Collectors.counting()));
        Map<String, Long> byTech = projects.stream().flatMap(p -> p.getTechnologies().stream())
                .collect(Collectors.groupingBy(t -> t, LinkedHashMap::new, Collectors.counting()));
        List<String> topTech = byTech.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(8).map(Map.Entry::getKey).toList();
        Integer completeness = projects.isEmpty() ? null : (int) Math.round(projects.stream()
                .map(this::completeness).mapToInt(PortfolioDtos.Completeness::score).average().orElse(0));
        return new PortfolioDtos.PortfolioSummary(projects.size(), completed, inProgress, featured, github, live,
                completeness, insight(projects), topTech, byCategory, byTech,
                projects.stream().filter(PortfolioProject::isFeatured).limit(4).map(this::view).toList());
    }

    public List<String> projectSkillEvidence(Long userId) {
        return repository.findByUserIdOrderByFeaturedDescUpdatedAtDesc(userId).stream()
                .filter(p -> p.getStatus() != PortfolioProject.Status.ARCHIVED)
                .flatMap(p -> p.getTechnologies().stream())
                .map(PortfolioService::normalizeTechnology)
                .map(v -> v.toLowerCase(Locale.ROOT))
                .distinct()
                .toList();
    }

    public String roleGap(Long userId, String targetRole) {
        List<PortfolioProject> projects = repository.findByUserIdOrderByFeaturedDescUpdatedAtDesc(userId);
        if (projects.isEmpty()) {
            return "Add at least one completed project to provide practical evidence.";
        }
        Set<String> cats = projects.stream().map(p -> p.getCategory().name()).collect(Collectors.toSet());
        String role = targetRole == null ? "" : targetRole.toLowerCase(Locale.ROOT);
        if (role.contains("backend") && cats.stream().noneMatch(c -> c.contains("BACKEND") || c.contains("FULL_STACK"))) {
            return "Consider adding a backend-focused project to strengthen target-role alignment.";
        }
        if (role.contains("frontend") && cats.stream().noneMatch(c -> c.contains("FRONTEND") || c.contains("WEB") || c.contains("FULL_STACK"))) {
            return "Consider adding a frontend project with clear UI and deployment evidence.";
        }
        if ((role.contains("data") || role.contains("analyst")) && cats.stream().noneMatch(c -> c.contains("DATA") || c.contains("AI_ML"))) {
            return "Consider adding a data project using real analysis and SQL/Python evidence.";
        }
        return "Portfolio has some target-role evidence. Feature the strongest completed projects on your resume.";
    }

    private PortfolioProject loadOwned(Long userId, Long projectId) {
        return repository.findByUserIdAndId(userId, projectId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Project not found."));
    }

    private void apply(PortfolioProject project, PortfolioDtos.ProjectRequest request) {
        if (request == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Project data is required.");
        }
        validateDates(request.startDate(), request.endDate());
        project.setTitle(required(request.title(), "Project name", 140));
        project.setDescription(trim(request.description(), 4000));
        project.setProblem(trim(request.problem(), 1500));
        project.setSolution(trim(request.solution(), 1500));
        project.setOutcome(trim(request.outcome(), 1500));
        project.setTechnologies(normalizeTechnologies(request.technologies()));
        project.setCategory(request.category() == null ? PortfolioProject.Category.OTHER : request.category());
        project.setWorkspaceCategory(request.workspaceCategory() == null ? PortfolioProject.WorkspaceCategory.PERSONAL : request.workspaceCategory());
        project.setLifecycle(request.lifecycle() == null ? lifecycleFromStatus(request.status()) : request.lifecycle());
        project.setRole(trim(request.role(), 120));
        project.setTargetUsers(trim(request.targetUsers(), 2000));
        project.setTargetRole(trim(request.targetRole(), 140));
        project.setGithubUrl(validateGithubUrl(request.githubUrl()));
        project.setLiveUrl(validateHttpsUrl(request.liveUrl(), "Live demo URL"));
        project.setStartDate(request.startDate());
        project.setEndDate(request.endDate());
        project.setTargetCompletionDate(request.targetCompletionDate());
        project.setStatus(request.status() == null ? PortfolioProject.Status.IN_PROGRESS : request.status());
        project.setFeatured(request.featured());
        project.setResumeSelected(request.resumeSelected());
        project.setHackathonMode(request.hackathonMode() || project.getWorkspaceCategory() == PortfolioProject.WorkspaceCategory.HACKATHON);
        project.setCompetitionId(request.competitionId());
        project.setCompetitionTeamId(request.competitionTeamId());
        project.setCompetitionProblemStatementId(request.competitionProblemStatementId());
        project.setMvpMustHave(normalizeShortList(request.mvpMustHave(), 30));
        project.setMvpShouldHave(normalizeShortList(request.mvpShouldHave(), 30));
        project.setMvpNiceToHave(normalizeShortList(request.mvpNiceToHave(), 30));
        GitHubMetadataClient.parseGitHubRepoUrl(project.getGithubUrl()).ifPresent(ref -> {
            project.setGithubOwner(ref.owner());
            project.setGithubRepo(ref.repo());
        });
    }

    private void applyMetadata(PortfolioProject project, GitHubMetadataClient.RepositoryMetadata metadata) {
        project.setGithubOwner(metadata.owner());
        project.setGithubRepo(metadata.name());
        project.setGithubPrimaryLanguage(metadata.primaryLanguage());
        project.setGithubTopics(normalizeTechnologies(metadata.topics()));
        project.setGithubStars(metadata.stars());
        project.setGithubForks(metadata.forks());
        project.setGithubCreatedAt(metadata.createdAt());
        project.setGithubUpdatedAt(metadata.updatedAt());
        project.setGithubReadmeAvailable(metadata.readmeAvailable());
        project.setGithubMetadataRefreshedAt(LocalDateTime.now());
    }

    private PortfolioDtos.ProjectView view(PortfolioProject p) {
        return new PortfolioDtos.ProjectView(p.getId(), p.getTitle(), p.getDescription(), p.getProblem(), p.getSolution(),
                p.getOutcome(), p.getTechnologies(), p.getCategory(), p.getWorkspaceCategory(), p.getLifecycle(),
                p.getRole(), p.getTargetUsers(), p.getTargetRole(), p.getGithubUrl(), p.getLiveUrl(),
                p.getStartDate(), p.getEndDate(), p.getTargetCompletionDate(), p.getStatus(), p.isFeatured(), p.isResumeSelected(),
                p.isHackathonMode(), p.getCompetitionId(), p.getCompetitionTeamId(), p.getCompetitionProblemStatementId(),
                p.getMvpMustHave(), p.getMvpShouldHave(), p.getMvpNiceToHave(), p.isDemoData(),
                new PortfolioDtos.GitHubMetadata(p.getGithubOwner(), p.getGithubRepo(), p.getGithubPrimaryLanguage(),
                        p.getGithubTopics(), p.getGithubStars(), p.getGithubForks(), p.getGithubCreatedAt(),
                        p.getGithubUpdatedAt(), p.isGithubReadmeAvailable(), p.getGithubMetadataRefreshedAt()),
                completeness(p), p.getLastAnalysis(), p.getLastAnalyzedAt(), p.getCreatedAt(), p.getUpdatedAt());
    }

    private PortfolioDtos.Completeness completeness(PortfolioProject p) {
        List<String> strengths = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        int score = 0;
        score += factor(p.getDescription(), 20, "Description complete", "Description missing", strengths, missing);
        score += p.getTechnologies().isEmpty() ? miss("Technology stack missing", missing) : add(20, "Technology stack added", strengths);
        score += factor(p.getRole(), 10, "Role explained", "Role missing", strengths, missing);
        score += factor(p.getProblem(), 10, "Problem described", "Problem statement missing", strengths, missing);
        score += factor(p.getOutcome(), 10, "Outcome described", "Outcome missing", strengths, missing);
        score += factor(p.getGithubUrl(), 15, "GitHub connected", "GitHub repository missing", strengths, missing);
        score += factor(p.getLiveUrl(), 10, "Live demo linked", "Live demo missing", strengths, missing);
        score += p.isGithubReadmeAvailable() ? add(5, "README detected", strengths) : miss("README not detected", missing);
        return new PortfolioDtos.Completeness(Math.min(100, score), strengths, missing);
    }

    private static int factor(String value, int points, String strength, String missingText, List<String> strengths, List<String> missing) {
        return value == null || value.isBlank() ? miss(missingText, missing) : add(points, strength, strengths);
    }

    private static int add(int points, String text, List<String> list) {
        list.add(text);
        return points;
    }

    private static int miss(String text, List<String> list) {
        list.add(text);
        return 0;
    }

    private String deterministicAnalysis(PortfolioProject p, StudentProfile profile) {
        PortfolioDtos.Completeness c = completeness(p);
        String roleGap = roleGap(p.getUserId(), profile == null ? null : profile.getCareerGoal());
        return """
                Strengths:
                - %s

                Improvements:
                - %s

                Resume suggestions:
                - %s

                Interview questions:
                - Explain the problem this project solves.
                - Walk through the technical decisions you made.

                Career relevance:
                - %s
                """.formatted(
                c.strengths().isEmpty() ? "Project exists in the portfolio." : String.join("; ", c.strengths()),
                c.missing().isEmpty() ? "Keep project information current." : String.join("; ", c.missing()),
                p.isResumeSelected() || p.isFeatured() ? "This project is a candidate for the resume if the description is accurate." : "Mark as featured or resume-selected only after reviewing the description.",
                roleGap);
    }

    private PortfolioDtos.AnalyzeResponse toAnalysisResponse(String text, boolean aiUsed) {
        return new PortfolioDtos.AnalyzeResponse(text, aiUsed, List.of(), List.of(), List.of(), List.of());
    }

    private String aiSystemPrompt() {
        return "You are StudentOS-AI Project Portfolio Analyzer. Use only supplied project, GitHub metadata and profile context. Do not invent features, metrics, users, scale, technologies, commits or business impact.";
    }

    private String aiProjectPrompt(PortfolioProject p, StudentProfile profile, String deterministic) {
        return """
                Project: %s
                Description: %s
                Problem: %s
                Solution: %s
                Outcome: %s
                Technologies: %s
                Category: %s
                Role: %s
                GitHub: %s
                GitHub primary language: %s
                README available: %s
                Target role: %s

                Deterministic evidence summary:
                %s

                Provide strengths, improvements, resume suggestions, career relevance and interview questions.
                """.formatted(p.getTitle(), p.getDescription(), p.getProblem(), p.getSolution(), p.getOutcome(),
                p.getTechnologies(), p.getCategory(), p.getRole(), p.getGithubUrl(), p.getGithubPrimaryLanguage(),
                p.isGithubReadmeAvailable(), profile == null ? null : profile.getCareerGoal(), deterministic);
    }

    private static boolean matches(PortfolioProject p, String q, String technology,
                                   PortfolioProject.Category category, PortfolioProject.Status status) {
        if (category != null && p.getCategory() != category) return false;
        if (status != null && p.getStatus() != status) return false;
        if (technology != null && !technology.isBlank()
                && p.getTechnologies().stream().noneMatch(t -> normalizeTechnology(t).equals(normalizeTechnology(technology)))) return false;
        if (q == null || q.isBlank()) return true;
        String needle = q.toLowerCase(Locale.ROOT);
        return (p.getTitle() != null && p.getTitle().toLowerCase(Locale.ROOT).contains(needle))
                || (p.getDescription() != null && p.getDescription().toLowerCase(Locale.ROOT).contains(needle))
                || p.getTechnologies().stream().anyMatch(t -> t.toLowerCase(Locale.ROOT).contains(needle));
    }

    private String insight(List<PortfolioProject> projects) {
        if (projects.isEmpty()) return "Build your first project portfolio.";
        long completed = projects.stream().filter(p -> p.getStatus() == PortfolioProject.Status.COMPLETED).count();
        if (completed == 0) return "Add a completed project to strengthen practical evidence.";
        long featured = projects.stream().filter(PortfolioProject::isFeatured).count();
        if (featured < 2) return "Feature 2-4 of your strongest completed projects for resume and placement review.";
        return "Portfolio has project evidence. Keep GitHub, demo links and outcomes current.";
    }

    private Optional<String> githubUsername(Long userId) {
        return profileRepository.findByUserId(userId)
                .map(StudentProfile::getGithubUrl)
                .flatMap(url -> {
                    try {
                        URI uri = URI.create(url);
                        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
                        if (!"https".equalsIgnoreCase(uri.getScheme()) || !("github.com".equals(host) || "www.github.com".equals(host))) {
                            return Optional.empty();
                        }
                        String user = uri.getPath().replaceFirst("^/", "").split("/")[0];
                        return user.matches("[A-Za-z0-9_.-]{1,120}") ? Optional.of(user) : Optional.empty();
                    } catch (IllegalArgumentException ex) {
                        return Optional.empty();
                    }
                });
    }

    private PortfolioDtos.RepositoryView repoView(GitHubMetadataClient.RepositoryMetadata m) {
        return new PortfolioDtos.RepositoryView(m.owner(), m.name(), m.fullName(), m.description(), m.htmlUrl(),
                m.primaryLanguage(), m.topics(), m.stars(), m.forks(), m.createdAt(), m.updatedAt(), m.readmeAvailable());
    }

    private List<PortfolioDtos.ProjectIdea> fallbackIdeas(StudentProfile profile, PortfolioDtos.PortfolioSummary summary) {
        String role = profile == null || profile.getCareerGoal() == null ? "software development" : profile.getCareerGoal();
        if (role.toLowerCase(Locale.ROOT).contains("backend")) {
            return List.of(new PortfolioDtos.ProjectIdea("Backend API Portfolio Project",
                    "Build a practical API around a real student or placement workflow.",
                    List.of("Authentication", "CRUD APIs", "Database schema", "API documentation", "Tests"),
                    List.of("Java", "Spring Boot", "SQL", "REST API", "Testing"),
                    List.of("Backend design", "Database modeling", "API testing"),
                    "INTERMEDIATE", "2-3 weeks", "Adds backend evidence for your target role."));
        }
        return List.of(new PortfolioDtos.ProjectIdea("Role-aligned Portfolio Project",
                "Build a project that demonstrates the missing skills in your current portfolio.",
                List.of("Clear problem statement", "Working demo", "README", "Resume-ready outcome"),
                summary.topTechnologies().isEmpty() ? List.of("GitHub", "Testing", "Documentation") : summary.topTechnologies(),
                List.of("Project planning", "Implementation", "Technical communication"),
                "INTERMEDIATE", "2-3 weeks", "Fills practical experience gaps using your current StudentOS data."));
    }

    private static PortfolioProject.Category inferCategory(List<String> technologies) {
        String joined = String.join(" ", technologies).toLowerCase(Locale.ROOT);
        if (joined.contains("spring") || joined.contains("node") || joined.contains("sql")) return PortfolioProject.Category.BACKEND;
        if (joined.contains("react") || joined.contains("css") || joined.contains("html")) return PortfolioProject.Category.FRONTEND;
        if (joined.contains("python") || joined.contains("pandas")) return PortfolioProject.Category.DATA_SCIENCE;
        return PortfolioProject.Category.OTHER;
    }

    private static PortfolioProject.Lifecycle lifecycleFromStatus(PortfolioProject.Status status) {
        if (status == PortfolioProject.Status.PLANNED) return PortfolioProject.Lifecycle.PLANNING;
        if (status == PortfolioProject.Status.COMPLETED) return PortfolioProject.Lifecycle.COMPLETED;
        if (status == PortfolioProject.Status.ARCHIVED) return PortfolioProject.Lifecycle.ARCHIVED;
        return PortfolioProject.Lifecycle.DEVELOPMENT;
    }

    private static List<String> merge(List<String> current, List<String> extra) {
        List<String> merged = new ArrayList<>();
        if (current != null) merged.addAll(current);
        if (extra != null) merged.addAll(extra);
        return normalizeTechnologies(merged);
    }

    private static List<String> normalizeTechnologies(List<String> values) {
        if (values == null) return List.of();
        return values.stream()
                .filter(v -> v != null && !v.isBlank())
                .map(PortfolioService::normalizeTechnology)
                .filter(v -> v.length() <= 50 && v.matches("[A-Za-z0-9+#./ _-]+"))
                .distinct()
                .limit(30)
                .toList();
    }

    private static List<String> normalizeShortList(List<String> values, int max) {
        if (values == null) return List.of();
        return values.stream()
                .filter(v -> v != null && !v.isBlank())
                .map(v -> trim(v, 120))
                .filter(Objects::nonNull)
                .distinct()
                .limit(max)
                .toList();
    }

    private static String normalizeTechnology(String value) {
        String normalized = value.trim().replace('-', ' ').replace('_', ' ').replaceAll("\\s+", " ");
        String lower = normalized.toLowerCase(Locale.ROOT);
        if (lower.equals("js")) return "JavaScript";
        if (lower.equals("ts")) return "TypeScript";
        if (lower.equals("sql") || lower.equals("dsa") || lower.equals("api") || lower.equals("rest api")) return lower.toUpperCase(Locale.ROOT);
        return Arrays.stream(lower.split(" "))
                .map(part -> part.isBlank() ? part : Character.toUpperCase(part.charAt(0)) + part.substring(1))
                .collect(Collectors.joining(" "));
    }

    private static String validateGithubUrl(String value) {
        if (value == null || value.isBlank()) return null;
        String trimmed = trim(value, 400);
        if (GitHubMetadataClient.parseGitHubRepoUrl(trimmed).isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "GitHub URL must be a public https://github.com/owner/repo URL.");
        }
        return trimmed;
    }

    private static String validateHttpsUrl(String value, String label) {
        if (value == null || value.isBlank()) return null;
        String trimmed = trim(value, 400);
        try {
            URI uri = URI.create(trimmed);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getHost().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, label + " must use https://.");
            }
            return trimmed;
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, label + " is malformed.");
        }
    }

    private static void validateDates(java.time.LocalDate start, java.time.LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "End date cannot be before start date.");
        }
    }

    private static String required(String value, String label, int max) {
        String trimmed = trim(value, max);
        if (trimmed == null || trimmed.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, label + " is required.");
        }
        return trimmed;
    }

    private static String trim(String value, int max) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Input is too long.");
        }
        return trimmed.isBlank() ? null : trimmed;
    }
}
