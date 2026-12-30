package com.studentos.portfolio;

import com.studentos.ai.provider.AIProvider;
import com.studentos.common.ApiException;
import com.studentos.notification.EventNotificationService;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeProject;
import com.studentos.resume.ResumeProjectRepository;
import com.studentos.resume.ResumeRepository;
import com.studentos.xp.XpService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ProjectWorkspaceService {

    private final PortfolioProjectRepository projectRepository;
    private final ProjectTaskRepository taskRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final ProjectRequirementRepository requirementRepository;
    private final ProjectFeatureRepository featureRepository;
    private final ProjectDocumentationRepository documentationRepository;
    private final ProjectTestItemRepository testRepository;
    private final ProjectDeploymentRepository deploymentRepository;
    private final ProjectTeamMemberRepository teamRepository;
    private final PortfolioService portfolioService;
    private final ProfileRepository profileRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeProjectRepository resumeProjectRepository;
    private final EventNotificationService notifications;
    private final XpService xpService;
    private final AIProvider aiProvider;

    @Autowired
    public ProjectWorkspaceService(PortfolioProjectRepository projectRepository,
                                   ProjectTaskRepository taskRepository,
                                   ProjectMilestoneRepository milestoneRepository,
                                   ProjectRequirementRepository requirementRepository,
                                   ProjectFeatureRepository featureRepository,
                                   ProjectDocumentationRepository documentationRepository,
                                   ProjectTestItemRepository testRepository,
                                   ProjectDeploymentRepository deploymentRepository,
                                   ProjectTeamMemberRepository teamRepository,
                                   PortfolioService portfolioService,
                                   ProfileRepository profileRepository,
                                   ResumeRepository resumeRepository,
                                   ResumeProjectRepository resumeProjectRepository,
                                   EventNotificationService notifications,
                                   XpService xpService,
                                   @Autowired(required = false) AIProvider aiProvider) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.milestoneRepository = milestoneRepository;
        this.requirementRepository = requirementRepository;
        this.featureRepository = featureRepository;
        this.documentationRepository = documentationRepository;
        this.testRepository = testRepository;
        this.deploymentRepository = deploymentRepository;
        this.teamRepository = teamRepository;
        this.portfolioService = portfolioService;
        this.profileRepository = profileRepository;
        this.resumeRepository = resumeRepository;
        this.resumeProjectRepository = resumeProjectRepository;
        this.notifications = notifications;
        this.xpService = xpService;
        this.aiProvider = aiProvider;
    }

    @Transactional(readOnly = true)
    public PortfolioDtos.WorkspaceOverview overview(Long userId, Long projectId) {
        PortfolioProject project = loadProject(userId, projectId);
        List<ProjectTask> tasks = taskRepository.findByProjectIdOrderByStatusAscPriorityDescUpdatedAtDesc(projectId);
        List<ProjectMilestone> milestones = milestoneRepository.findByProjectIdOrderByTargetDateAscIdAsc(projectId);
        long total = tasks.size();
        long completed = tasks.stream().filter(t -> t.getStatus() == ProjectTask.Status.COMPLETED).count();
        long blocked = tasks.stream().filter(t -> t.getStatus() == ProjectTask.Status.BLOCKED).count();
        long inProgress = tasks.stream().filter(t -> t.getStatus() == ProjectTask.Status.IN_PROGRESS).count();
        long passed = testRepository.countByProjectIdAndStatus(projectId, ProjectTestItem.Status.PASS);
        long failed = testRepository.countByProjectIdAndStatus(projectId, ProjectTestItem.Status.FAIL);
        long testBlocked = testRepository.countByProjectIdAndStatus(projectId, ProjectTestItem.Status.BLOCKED);
        long tests = testRepository.countByProjectId(projectId);
        long pending = testRepository.countByProjectIdAndStatus(projectId, ProjectTestItem.Status.TODO);
        Integer progress = total == 0 ? 0 : (int) Math.round(completed * 100.0 / total);
        String deadline = deadlineStatus(project.getTargetCompletionDate());
        String health = health(project, progress, blocked, failed, deadline);
        ProjectMilestone current = milestones.stream()
                .filter(m -> m.getStatus() == ProjectMilestone.Status.IN_PROGRESS)
                .findFirst()
                .orElse(milestones.stream().filter(m -> m.getStatus() != ProjectMilestone.Status.COMPLETED).findFirst().orElse(null));
        return new PortfolioDtos.WorkspaceOverview(
                portfolioService.get(userId, projectId),
                progress,
                health,
                deadline,
                daysRemaining(project.getTargetCompletionDate()),
                current == null ? null : milestoneView(current),
                new PortfolioDtos.TaskStats(total, completed, blocked, inProgress),
                new PortfolioDtos.TestStats(tests, passed, failed, testBlocked, pending),
                demoReadiness(project, tasks, tests, passed),
                demoChecklist(project, tasks, tests, passed));
    }

    @Transactional(readOnly = true)
    public List<PortfolioDtos.TaskView> tasks(Long userId, Long projectId) {
        loadProject(userId, projectId);
        return taskRepository.findByProjectIdOrderByStatusAscPriorityDescUpdatedAtDesc(projectId).stream().map(this::taskView).toList();
    }

    @Transactional
    public PortfolioDtos.TaskView saveTask(Long userId, Long projectId, Long taskId, PortfolioDtos.TaskRequest request) {
        loadProject(userId, projectId);
        ProjectTask task = taskId == null ? new ProjectTask() : taskRepository.findByProjectIdAndId(projectId, taskId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Task not found."));
        ProjectTask.Status previous = task.getStatus();
        task.setProjectId(projectId);
        task.setTitle(required(request.title(), "Task title", 180));
        task.setDescription(trim(request.description(), 2000));
        task.setStatus(request.status() == null ? ProjectTask.Status.TODO : request.status());
        task.setPriority(request.priority() == null ? ProjectTask.Priority.MEDIUM : request.priority());
        task.setEstimatedMinutes(request.estimatedMinutes() == null ? null : Math.max(5, Math.min(600, request.estimatedMinutes())));
        task.setAssignee(trim(request.assignee(), 120));
        task.setMilestoneId(validateMilestone(projectId, request.milestoneId()));
        task.setDependsOnTaskId(validateDependency(projectId, taskId, request.dependsOnTaskId()));
        boolean newlyCompleted = task.getStatus() == ProjectTask.Status.COMPLETED && previous != ProjectTask.Status.COMPLETED;
        if (newlyCompleted) {
            task.setCompletedAt(LocalDateTime.now());
        } else if (task.getStatus() != ProjectTask.Status.COMPLETED) {
            task.setCompletedAt(null);
        }
        task = taskRepository.save(task);
        if (newlyCompleted) {
            xpService.awardProjectTaskCompleted(userId, task.getId());
            notifications.projectTaskCompleted(userId, projectId, task.getTitle());
        }
        return taskView(task);
    }

    @Transactional
    public void deleteTask(Long userId, Long projectId, Long taskId) {
        loadProject(userId, projectId);
        taskRepository.delete(taskRepository.findByProjectIdAndId(projectId, taskId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Task not found.")));
    }

    @Transactional(readOnly = true)
    public List<PortfolioDtos.ProjectMilestoneView> milestones(Long userId, Long projectId) {
        loadProject(userId, projectId);
        return milestoneRepository.findByProjectIdOrderByTargetDateAscIdAsc(projectId).stream().map(this::milestoneView).toList();
    }

    @Transactional
    public PortfolioDtos.ProjectMilestoneView saveMilestone(Long userId, Long projectId, Long milestoneId, PortfolioDtos.MilestoneRequest request) {
        loadProject(userId, projectId);
        ProjectMilestone milestone = milestoneId == null ? new ProjectMilestone() : milestoneRepository.findByProjectIdAndId(projectId, milestoneId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Milestone not found."));
        ProjectMilestone.Status previous = milestone.getStatus();
        milestone.setProjectId(projectId);
        milestone.setTitle(required(request.title(), "Milestone title", 160));
        milestone.setDescription(trim(request.description(), 2000));
        milestone.setStatus(request.status() == null ? ProjectMilestone.Status.NOT_STARTED : request.status());
        milestone.setTargetDate(request.targetDate());
        boolean newlyCompleted = milestone.getStatus() == ProjectMilestone.Status.COMPLETED && previous != ProjectMilestone.Status.COMPLETED;
        if (newlyCompleted) {
            milestone.setCompletedAt(LocalDateTime.now());
        }
        milestone = milestoneRepository.save(milestone);
        if (newlyCompleted) {
            xpService.awardProjectMilestoneCompleted(userId, milestone.getId());
            notifications.projectMilestoneCompleted(userId, projectId, milestone.getTitle());
        }
        return milestoneView(milestone);
    }

    @Transactional(readOnly = true)
    public List<PortfolioDtos.RequirementView> requirements(Long userId, Long projectId) {
        loadProject(userId, projectId);
        return requirementRepository.findByProjectIdOrderByPriorityDescUpdatedAtDesc(projectId).stream().map(this::requirementView).toList();
    }

    @Transactional
    public PortfolioDtos.RequirementView saveRequirement(Long userId, Long projectId, Long id, PortfolioDtos.RequirementRequest request) {
        loadProject(userId, projectId);
        ProjectRequirement r = id == null ? new ProjectRequirement() : requirementRepository.findByProjectIdAndId(projectId, id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Requirement not found."));
        r.setProjectId(projectId);
        r.setTitle(required(request.title(), "Requirement title", 180));
        r.setDescription(trim(request.description(), 2000));
        r.setPriority(request.priority() == null ? ProjectRequirement.Priority.MEDIUM : request.priority());
        r.setStatus(request.status() == null ? ProjectRequirement.Status.TODO : request.status());
        return requirementView(requirementRepository.save(r));
    }

    @Transactional(readOnly = true)
    public List<PortfolioDtos.FeatureView> features(Long userId, Long projectId) {
        loadProject(userId, projectId);
        return featureRepository.findByProjectIdOrderByPriorityDescUpdatedAtDesc(projectId).stream().map(this::featureView).toList();
    }

    @Transactional
    public PortfolioDtos.FeatureView saveFeature(Long userId, Long projectId, Long id, PortfolioDtos.FeatureRequest request) {
        loadProject(userId, projectId);
        ProjectFeature f = id == null ? new ProjectFeature() : featureRepository.findByProjectIdAndId(projectId, id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Feature not found."));
        f.setProjectId(projectId);
        f.setName(required(request.name(), "Feature name", 160));
        f.setDescription(trim(request.description(), 2000));
        f.setPriority(request.priority() == null ? ProjectFeature.Priority.MEDIUM : request.priority());
        f.setStatus(request.status() == null ? ProjectFeature.Status.TODO : request.status());
        f.setEstimatedEffort(trim(request.estimatedEffort(), 80));
        return featureView(featureRepository.save(f));
    }

    @Transactional(readOnly = true)
    public List<PortfolioDtos.DocumentationView> documentation(Long userId, Long projectId) {
        loadProject(userId, projectId);
        return documentationRepository.findByProjectIdOrderBySectionAsc(projectId).stream().map(this::documentationView).toList();
    }

    @Transactional
    public PortfolioDtos.DocumentationView saveDocumentation(Long userId, Long projectId, PortfolioDtos.DocumentationRequest request) {
        loadProject(userId, projectId);
        ProjectDocumentation.Section section = request.section() == null ? ProjectDocumentation.Section.OVERVIEW : request.section();
        ProjectDocumentation doc = documentationRepository.findByProjectIdAndSection(projectId, section).orElseGet(ProjectDocumentation::new);
        doc.setProjectId(projectId);
        doc.setSection(section);
        doc.setContent(required(request.content(), "Documentation content", 8000));
        return documentationView(documentationRepository.save(doc));
    }

    @Transactional(readOnly = true)
    public List<PortfolioDtos.TestItemView> tests(Long userId, Long projectId) {
        loadProject(userId, projectId);
        return testRepository.findByProjectIdOrderByCategoryAscUpdatedAtDesc(projectId).stream().map(this::testView).toList();
    }

    @Transactional
    public PortfolioDtos.TestItemView saveTest(Long userId, Long projectId, Long id, PortfolioDtos.TestItemRequest request) {
        loadProject(userId, projectId);
        ProjectTestItem item = id == null ? new ProjectTestItem() : testRepository.findByProjectIdAndId(projectId, id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Test item not found."));
        item.setProjectId(projectId);
        item.setCategory(request.category() == null ? ProjectTestItem.Category.UNIT : request.category());
        item.setTitle(required(request.title(), "Test title", 180));
        item.setStatus(request.status() == null ? ProjectTestItem.Status.TODO : request.status());
        item.setNotes(trim(request.notes(), 2000));
        return testView(testRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<PortfolioDtos.DeploymentView> deployments(Long userId, Long projectId) {
        loadProject(userId, projectId);
        return deploymentRepository.findByProjectIdOrderByEnvironmentAsc(projectId).stream().map(this::deploymentView).toList();
    }

    @Transactional
    public PortfolioDtos.DeploymentView saveDeployment(Long userId, Long projectId, Long id, PortfolioDtos.DeploymentRequest request) {
        loadProject(userId, projectId);
        ProjectDeployment deployment = id == null ? new ProjectDeployment() : deploymentRepository.findByProjectIdAndId(projectId, id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Deployment not found."));
        deployment.setProjectId(projectId);
        deployment.setEnvironment(request.environment() == null ? ProjectDeployment.Environment.DEVELOPMENT : request.environment());
        deployment.setPlatform(trim(request.platform(), 120));
        deployment.setDeploymentUrl(validateHttpsUrl(request.deploymentUrl()));
        deployment.setStatus(request.status() == null ? ProjectDeployment.Status.NOT_DEPLOYED : request.status());
        deployment.setLastDeploymentAt(request.lastDeploymentAt());
        deployment.setNotes(trim(request.notes(), 2000));
        return deploymentView(deploymentRepository.save(deployment));
    }

    @Transactional(readOnly = true)
    public List<PortfolioDtos.TeamMemberView> team(Long userId, Long projectId) {
        loadProject(userId, projectId);
        return teamRepository.findByProjectIdOrderByRoleAscJoinedAtAsc(projectId).stream().map(this::teamView).toList();
    }

    @Transactional
    public PortfolioDtos.TeamMemberView addTeamMember(Long userId, Long projectId, PortfolioDtos.TeamMemberRequest request) {
        PortfolioProject project = loadProject(userId, projectId);
        if (!project.getUserId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the owner can manage team members.");
        }
        if (request.memberUserId() == null || request.memberUserId().equals(userId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A different authenticated student is required.");
        }
        ProjectTeamMember member = teamRepository.findByProjectIdAndMemberUserId(projectId, request.memberUserId()).orElseGet(ProjectTeamMember::new);
        member.setProjectId(projectId);
        member.setMemberUserId(request.memberUserId());
        member.setRole(request.role() == null ? ProjectTeamMember.Role.DEVELOPER : request.role());
        notifications.projectTeamMemberAdded(userId, projectId, project.getTitle());
        return teamView(teamRepository.save(member));
    }

    @Transactional
    public PortfolioDtos.ProjectView convertToPortfolio(Long userId, Long projectId) {
        PortfolioProject project = loadOwnedProject(userId, projectId);
        if (project.getLifecycle() != PortfolioProject.Lifecycle.COMPLETED && project.getStatus() != PortfolioProject.Status.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only completed projects can be added to the portfolio.");
        }
        project.setFeatured(true);
        project.setResumeSelected(true);
        project.setStatus(PortfolioProject.Status.COMPLETED);
        project.setLifecycle(PortfolioProject.Lifecycle.COMPLETED);
        notifications.projectAddedToPortfolio(userId, projectId, project.getTitle());
        return portfolioService.get(userId, projectRepository.save(project).getId());
    }

    @Transactional
    public PortfolioDtos.ProjectView addToResume(Long userId, Long projectId) {
        PortfolioProject project = loadOwnedProject(userId, projectId);
        project.setResumeSelected(true);
        project = projectRepository.save(project);
        upsertResumeProject(userId, project);
        return portfolioService.get(userId, project.getId());
    }

    @Transactional
    public List<PortfolioDtos.TaskView> acceptSuggestedTasks(Long userId, Long projectId, PortfolioDtos.AcceptSuggestedTasksRequest request) {
        loadProject(userId, projectId);
        List<PortfolioDtos.TaskRequest> tasks = request == null || request.tasks() == null ? List.of() : request.tasks();
        return tasks.stream()
                .limit(20)
                .map(task -> saveTask(userId, projectId, null, task))
                .toList();
    }

    @Transactional(readOnly = true)
    public PortfolioDtos.AiPlanResponse aiPlan(Long userId, Long projectId, PortfolioDtos.AiPlanRequest request) {
        PortfolioProject project = loadProject(userId, projectId);
        String mode = request == null || request.mode() == null ? "PLAN" : request.mode().toUpperCase();
        List<PortfolioDtos.TaskRequest> suggestions = defaultSuggestedTasks(project);
        String fallback = fallbackPlan(mode, project, suggestions);
        if (aiProvider != null && aiProvider.isEnabled()) {
            try {
                StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
                String answer = aiProvider.generate(aiSystemPrompt(), aiPrompt(mode, request == null ? null : request.question(), project, profile));
                return new PortfolioDtos.AiPlanResponse(mode, answer, true, suggestions);
            } catch (RuntimeException ignored) {
                return new PortfolioDtos.AiPlanResponse(mode, fallback, false, suggestions);
            }
        }
        return new PortfolioDtos.AiPlanResponse(mode, fallback, false, suggestions);
    }

    private PortfolioProject loadOwnedProject(Long userId, Long projectId) {
        return projectRepository.findByUserIdAndId(userId, projectId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Project not found."));
    }

    private PortfolioProject loadProject(Long userId, Long projectId) {
        PortfolioProject project = projectRepository.findByUserIdAndId(userId, projectId).orElse(null);
        if (project != null) return project;
        return teamRepository.findByProjectIdAndMemberUserId(projectId, userId)
                .flatMap(member -> projectRepository.findById(projectId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Project not found."));
    }

    private void upsertResumeProject(Long userId, PortfolioProject project) {
        Resume resume = resumeRepository.findFirstByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(userId)
                .orElseGet(() -> {
                    Resume created = new Resume();
                    created.setUserId(userId);
                    created.setTitle("Project Resume");
                    StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
                    if (profile != null) {
                        created.setCareerObjective(profile.getCareerGoal());
                        created.setGithubUrl(profile.getGithubUrl());
                        created.setLinkedinUrl(profile.getLinkedinUrl());
                    }
                    return resumeRepository.save(created);
                });
        List<ResumeProject> existingProjects = resumeProjectRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId());
        ResumeProject resumeProject = existingProjects.stream()
                .filter(p -> has(project.getGithubUrl()) && project.getGithubUrl().equalsIgnoreCase(nullToBlank(p.getGithubUrl())))
                .findFirst()
                .or(() -> resumeProjectRepository.findFirstByResumeIdAndNameIgnoreCase(resume.getId(), project.getTitle()))
                .orElseGet(ResumeProject::new);
        resumeProject.setResumeId(resume.getId());
        resumeProject.setName(project.getTitle());
        resumeProject.setDescription(resumeDescription(project));
        resumeProject.setTechnologies(project.getTechnologies());
        resumeProject.setGithubUrl(project.getGithubUrl());
        resumeProject.setLiveUrl(project.getLiveUrl());
        resumeProject.setStartDate(project.getStartDate());
        resumeProject.setEndDate(project.getEndDate());
        if (resumeProject.getDisplayOrder() == 0) {
            int nextOrder = existingProjects.stream().mapToInt(ResumeProject::getDisplayOrder).max().orElse(0) + 1;
            resumeProject.setDisplayOrder(nextOrder);
        }
        resumeProjectRepository.save(resumeProject);
    }

    private Long validateMilestone(Long projectId, Long milestoneId) {
        if (milestoneId == null) return null;
        milestoneRepository.findByProjectIdAndId(projectId, milestoneId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Milestone does not belong to this project."));
        return milestoneId;
    }

    private Long validateDependency(Long projectId, Long taskId, Long dependsOnTaskId) {
        if (dependsOnTaskId == null) return null;
        if (taskId != null && taskId.equals(dependsOnTaskId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A task cannot depend on itself.");
        }
        taskRepository.findByProjectIdAndId(projectId, dependsOnTaskId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Dependency task does not belong to this project."));
        return dependsOnTaskId;
    }

    private String health(PortfolioProject project, Integer progress, long blockedTasks, long failedTests, String deadline) {
        if (project.getLifecycle() == PortfolioProject.Lifecycle.COMPLETED || project.getStatus() == PortfolioProject.Status.COMPLETED) return "COMPLETED";
        if (blockedTasks > 0 || failedTests > 0) return "BLOCKED";
        if ("OVERDUE".equals(deadline)) return "AT_RISK";
        if ("DUE_SOON".equals(deadline) && progress < 70) return "AT_RISK";
        return "HEALTHY";
    }

    private String deadlineStatus(LocalDate target) {
        if (target == null) return "NO_DEADLINE";
        long days = ChronoUnit.DAYS.between(LocalDate.now(), target);
        if (days < 0) return "OVERDUE";
        if (days <= 3) return "DUE_SOON";
        return "ON_TRACK";
    }

    private Long daysRemaining(LocalDate target) {
        return target == null ? null : ChronoUnit.DAYS.between(LocalDate.now(), target);
    }

    private Integer demoReadiness(PortfolioProject project, List<ProjectTask> tasks, long tests, long passed) {
        int score = 0;
        if (has(project.getProblem())) score++;
        if (has(project.getSolution()) || has(project.getDescription())) score++;
        if (!project.getMvpMustHave().isEmpty()) score++;
        if (!project.getTechnologies().isEmpty()) score++;
        if (tasks.stream().anyMatch(t -> t.getStatus() == ProjectTask.Status.COMPLETED)) score++;
        if (has(project.getGithubUrl())) score++;
        if (tests > 0 && passed > 0) score++;
        if (has(project.getLiveUrl())) score++;
        if (project.getLifecycle() == PortfolioProject.Lifecycle.DEPLOYMENT || project.getLifecycle() == PortfolioProject.Lifecycle.COMPLETED) score++;
        if (project.isFeatured() || project.isResumeSelected()) score++;
        return score;
    }

    private List<String> demoChecklist(PortfolioProject project, List<ProjectTask> tasks, long tests, long passed) {
        return List.of(
                item("Problem explained", has(project.getProblem())),
                item("Solution described", has(project.getSolution()) || has(project.getDescription())),
                item("MVP scope selected", !project.getMvpMustHave().isEmpty()),
                item("Technology stack selected", !project.getTechnologies().isEmpty()),
                item("Implementation task completed", tasks.stream().anyMatch(t -> t.getStatus() == ProjectTask.Status.COMPLETED)),
                item("GitHub repository linked", has(project.getGithubUrl())),
                item("Testing evidence added", tests > 0 && passed > 0),
                item("Live demo linked", has(project.getLiveUrl())),
                item("Deployment stage reached", project.getLifecycle() == PortfolioProject.Lifecycle.DEPLOYMENT || project.getLifecycle() == PortfolioProject.Lifecycle.COMPLETED),
                item("Portfolio/resume readiness marked", project.isFeatured() || project.isResumeSelected())
        );
    }

    private String fallbackPlan(String mode, PortfolioProject project, List<PortfolioDtos.TaskRequest> suggestions) {
        return switch (mode) {
            case "ARCHITECTURE" -> "AI-generated proposal: Use a small frontend, an authenticated backend API, a relational database for project data, and server-side AI calls. Validate this against your actual stack before building.";
            case "DATABASE" -> "AI-generated proposal: model users, projects, milestones, tasks, requirements, tests and deployments. Add indexes on project ownership and status fields.";
            case "API" -> "AI-generated proposal: expose authenticated CRUD endpoints for projects, tasks, milestones, documentation, tests and deployments. Every route must verify project ownership or team membership.";
            case "TESTING" -> "AI-generated proposal: cover project CRUD, task completion, milestone completion, ownership checks, URL validation, AI fallback and GitHub failure.";
            case "DEPLOYMENT" -> "AI-generated proposal: prepare env vars, database migration, build commands, health checks, seeded demo data, monitoring and rollback notes. Do not mark deployed until you verify the deployment.";
            case "DOCUMENTATION" -> "AI-generated proposal: document overview, features, architecture, installation, API, database, testing, deployment and future scope using only implemented functionality.";
            default -> "AI suggestions: " + suggestions.stream().map(PortfolioDtos.TaskRequest::title).toList();
        };
    }

    private List<PortfolioDtos.TaskRequest> defaultSuggestedTasks(PortfolioProject project) {
        return List.of(
                new PortfolioDtos.TaskRequest("Define MVP scope", "List must-have, should-have and nice-to-have features.", ProjectTask.Status.TODO, ProjectTask.Priority.HIGH, 45, null, null, null),
                new PortfolioDtos.TaskRequest("Design data model", "Write entities, relationships, indexes and validation rules.", ProjectTask.Status.TODO, ProjectTask.Priority.HIGH, 60, null, null, null),
                new PortfolioDtos.TaskRequest("Build core workflow", "Implement the smallest usable workflow for " + project.getTitle() + ".", ProjectTask.Status.TODO, ProjectTask.Priority.CRITICAL, 120, null, null, null),
                new PortfolioDtos.TaskRequest("Add tests", "Create unit, API and security tests for the core workflow.", ProjectTask.Status.TODO, ProjectTask.Priority.HIGH, 90, null, null, null),
                new PortfolioDtos.TaskRequest("Prepare demo", "Add demo data, README notes, and a short walkthrough.", ProjectTask.Status.TODO, ProjectTask.Priority.MEDIUM, 60, null, null, null)
        );
    }

    private String aiSystemPrompt() {
        return "You are StudentOS-AI Project Builder. Use only supplied project facts. Do not claim features, APIs, databases, deployments, GitHub repositories, tests or metrics exist unless supplied as true context.";
    }

    private String aiPrompt(String mode, String question, PortfolioProject project, StudentProfile profile) {
        return """
                Mode: %s
                Question: %s
                Project: %s
                Problem: %s
                Description: %s
                Target users: %s
                Target role: %s
                Student career goal: %s
                Stack: %s
                Lifecycle: %s
                GitHub linked: %s
                Live demo linked: %s
                Hackathon mode: %s
                Provide concise planning help and clearly label proposals as suggestions.
                """.formatted(mode, question, project.getTitle(), project.getProblem(), project.getDescription(),
                project.getTargetUsers(), project.getTargetRole(), profile == null ? null : profile.getCareerGoal(),
                project.getTechnologies(), project.getLifecycle(), has(project.getGithubUrl()), has(project.getLiveUrl()), project.isHackathonMode());
    }

    private PortfolioDtos.TaskView taskView(ProjectTask t) {
        return new PortfolioDtos.TaskView(t.getId(), t.getProjectId(), t.getMilestoneId(), t.getDependsOnTaskId(), t.getTitle(),
                t.getDescription(), t.getStatus(), t.getPriority(), t.getEstimatedMinutes(), t.getAssignee(),
                t.getCompletedAt(), t.getCreatedAt(), t.getUpdatedAt());
    }

    private PortfolioDtos.ProjectMilestoneView milestoneView(ProjectMilestone m) {
        return new PortfolioDtos.ProjectMilestoneView(m.getId(), m.getTitle(), m.getDescription(), m.getStatus(),
                m.getTargetDate(), m.getCompletedAt(), m.getCreatedAt(), m.getUpdatedAt());
    }

    private PortfolioDtos.RequirementView requirementView(ProjectRequirement r) {
        return new PortfolioDtos.RequirementView(r.getId(), r.getTitle(), r.getDescription(), r.getPriority(), r.getStatus(), r.getCreatedAt(), r.getUpdatedAt());
    }

    private PortfolioDtos.FeatureView featureView(ProjectFeature f) {
        return new PortfolioDtos.FeatureView(f.getId(), f.getName(), f.getDescription(), f.getPriority(), f.getStatus(), f.getEstimatedEffort(), f.getCreatedAt(), f.getUpdatedAt());
    }

    private PortfolioDtos.DocumentationView documentationView(ProjectDocumentation d) {
        return new PortfolioDtos.DocumentationView(d.getId(), d.getSection(), d.getContent(), d.getCreatedAt(), d.getUpdatedAt());
    }

    private PortfolioDtos.TestItemView testView(ProjectTestItem t) {
        return new PortfolioDtos.TestItemView(t.getId(), t.getCategory(), t.getTitle(), t.getStatus(), t.getNotes(), t.getCreatedAt(), t.getUpdatedAt());
    }

    private PortfolioDtos.DeploymentView deploymentView(ProjectDeployment d) {
        return new PortfolioDtos.DeploymentView(d.getId(), d.getEnvironment(), d.getPlatform(), d.getDeploymentUrl(), d.getStatus(), d.getLastDeploymentAt(), d.getNotes(), d.getCreatedAt(), d.getUpdatedAt());
    }

    private PortfolioDtos.TeamMemberView teamView(ProjectTeamMember m) {
        return new PortfolioDtos.TeamMemberView(m.getId(), m.getMemberUserId(), m.getRole(), m.getJoinedAt());
    }

    private static String item(String label, boolean done) {
        return (done ? "[x] " : "[ ] ") + label;
    }

    private static String resumeDescription(PortfolioProject project) {
        String value = has(project.getOutcome()) ? project.getOutcome()
                : has(project.getSolution()) ? project.getSolution()
                : has(project.getDescription()) ? project.getDescription()
                : project.getProblem();
        return trim(value, 2000);
    }

    private static boolean has(String value) {
        return value != null && !value.isBlank();
    }

    private static String nullToBlank(String value) {
        return value == null ? "" : value;
    }

    private static String required(String value, String label, int max) {
        String trimmed = trim(value, max);
        if (trimmed == null) throw new ApiException(HttpStatus.BAD_REQUEST, label + " is required.");
        return trimmed;
    }

    private static String trim(String value, int max) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.length() > max) throw new ApiException(HttpStatus.BAD_REQUEST, "Input is too long.");
        return trimmed.isBlank() ? null : trimmed;
    }

    private static String validateHttpsUrl(String value) {
        if (value == null || value.isBlank()) return null;
        String trimmed = trim(value, 400);
        try {
            URI uri = URI.create(trimmed);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getHost().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Deployment URL must use https://.");
            }
            return trimmed;
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Deployment URL is malformed.");
        }
    }
}
