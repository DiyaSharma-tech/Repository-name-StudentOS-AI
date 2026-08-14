package com.studentos.competition;

import com.studentos.activity.ActivityEventType;
import com.studentos.ai.provider.AIProvider;
import com.studentos.auth.UserRepository;
import com.studentos.common.ApiException;
import com.studentos.notification.EventNotificationService;
import com.studentos.portfolio.PortfolioDtos;
import com.studentos.portfolio.PortfolioProject;
import com.studentos.portfolio.PortfolioProjectRepository;
import com.studentos.portfolio.PortfolioService;
import com.studentos.portfolio.ProjectDeployment;
import com.studentos.portfolio.ProjectDocumentation;
import com.studentos.portfolio.ProjectFeature;
import com.studentos.portfolio.ProjectMilestone;
import com.studentos.portfolio.ProjectRequirement;
import com.studentos.portfolio.ProjectTask;
import com.studentos.portfolio.ProjectTestItem;
import com.studentos.portfolio.ProjectWorkspaceService;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class CompetitionService {
    private final CompetitionEventRepository events;
    private final CompetitionParticipationRepository participations;
    private final CompetitionProblemStatementRepository problems;
    private final CompetitionTeamRepository teams;
    private final CompetitionTeamMemberRepository members;
    private final CompetitionTeamInvitationRepository invitations;
    private final PortfolioService portfolioService;
    private final PortfolioProjectRepository projectRepository;
    private final ProjectWorkspaceService workspaceService;
    private final ProfileRepository profileRepository;
    private final UserRepository userRepository;
    private final EventNotificationService notifications;
    private final AIProvider aiProvider;

    @Autowired
    public CompetitionService(CompetitionEventRepository events,
                              CompetitionParticipationRepository participations,
                              CompetitionProblemStatementRepository problems,
                              CompetitionTeamRepository teams,
                              CompetitionTeamMemberRepository members,
                              CompetitionTeamInvitationRepository invitations,
                              PortfolioService portfolioService,
                              PortfolioProjectRepository projectRepository,
                              ProjectWorkspaceService workspaceService,
                              ProfileRepository profileRepository,
                              UserRepository userRepository,
                              EventNotificationService notifications,
                              @Autowired(required = false) AIProvider aiProvider) {
        this.events = events;
        this.participations = participations;
        this.problems = problems;
        this.teams = teams;
        this.members = members;
        this.invitations = invitations;
        this.portfolioService = portfolioService;
        this.projectRepository = projectRepository;
        this.workspaceService = workspaceService;
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
        this.notifications = notifications;
        this.aiProvider = aiProvider;
    }

    @Transactional(readOnly = true)
    public List<CompetitionDtos.EventCard> discover(Long userId, CompetitionEvent.EventType type, String q) {
        String search = q == null ? "" : q.toLowerCase(Locale.ROOT).trim();
        return events.findByStatusOrderBySubmissionDeadlineAscRegistrationDeadlineAsc(CompetitionEvent.Status.ACTIVE).stream()
                .filter(e -> type == null || e.getEventType() == type)
                .filter(e -> search.isBlank()
                        || contains(e.getTitle(), search)
                        || contains(e.getOrganizer(), search)
                        || contains(e.getDescription(), search)
                        || e.getSkills().stream().anyMatch(s -> contains(s, search)))
                .map(e -> card(userId, e))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CompetitionDtos.EventCard> mine(Long userId, String bucket) {
        Set<CompetitionParticipation.LifecycleStatus> statuses = switch ((bucket == null ? "" : bucket).toUpperCase(Locale.ROOT)) {
            case "SAVED" -> Set.of();
            case "COMPLETED" -> Set.of(CompetitionParticipation.LifecycleStatus.COMPLETED, CompetitionParticipation.LifecycleStatus.SUBMITTED, CompetitionParticipation.LifecycleStatus.RESULT_PENDING);
            case "UPCOMING" -> Set.of(CompetitionParticipation.LifecycleStatus.INTERESTED, CompetitionParticipation.LifecycleStatus.REGISTERED);
            default -> Set.of(CompetitionParticipation.LifecycleStatus.TEAM_FORMING, CompetitionParticipation.LifecycleStatus.PROBLEM_SELECTED,
                    CompetitionParticipation.LifecycleStatus.PLANNING, CompetitionParticipation.LifecycleStatus.DEVELOPMENT,
                    CompetitionParticipation.LifecycleStatus.TESTING, CompetitionParticipation.LifecycleStatus.SUBMISSION_READY);
        };
        return participations.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .filter(p -> !"SAVED".equalsIgnoreCase(bucket) || p.isSaved())
                .filter(p -> statuses.isEmpty() || statuses.contains(p.getLifecycleStatus()))
                .map(p -> events.findById(p.getCompetitionId()).map(e -> card(userId, e)).orElse(null))
                .filter(v -> v != null)
                .toList();
    }

    @Transactional(readOnly = true)
    public CompetitionDtos.EventDetail detail(Long userId, Long id) {
        CompetitionEvent event = event(id);
        CompetitionParticipation p = participation(userId, id, false);
        List<CompetitionDtos.ProblemView> problemViews = problems.findByCompetitionIdOrderByIdAsc(id).stream()
                .map(problem -> problemView(problem, p != null && problem.getId().equals(p.getProblemStatementId())))
                .toList();
        CompetitionDtos.TeamView team = p == null || p.getTeamId() == null ? null : teamView(event, team(p.getTeamId()));
        return new CompetitionDtos.EventDetail(
                card(userId, event),
                event.getDescription(),
                event.getRules(),
                event.getTeamRequirements(),
                event.getTechnologyRequirements(),
                event.getPrizeInfo(),
                event.getOfficialUrl(),
                event.getSubmissionRequirements(),
                event.getResources(),
                timeline(event),
                problemViews,
                team,
                p == null ? null : p.getProjectId(),
                readiness(userId, id),
                p == null ? null : submissionView(p)
        );
    }

    @Transactional
    public CompetitionDtos.EventCard createEvent(CompetitionDtos.EventRequest request) {
        CompetitionEvent event = new CompetitionEvent();
        apply(event, request, false);
        return card(null, events.save(event));
    }

    @Transactional
    public CompetitionDtos.ProblemView addProblem(Long competitionId, CompetitionDtos.ProblemRequest request) {
        event(competitionId);
        CompetitionProblemStatement problem = new CompetitionProblemStatement();
        problem.setCompetitionId(competitionId);
        problem.setTitle(required(request.title(), "Problem title", 200));
        problem.setDescription(trim(request.description(), 8000));
        problem.setCategory(trim(request.category(), 120));
        problem.setDifficulty(trim(request.difficulty(), 60));
        problem.setRequirements(cleanList(request.requirements(), 30));
        problem.setConstraintsText(trim(request.constraintsText(), 4000));
        problem.setSubmissionRequirements(cleanList(request.submissionRequirements(), 30));
        return problemView(problems.save(problem), false);
    }

    @Transactional
    public CompetitionDtos.EventCard save(Long userId, Long competitionId) {
        CompetitionEvent event = event(competitionId);
        CompetitionParticipation p = participation(userId, competitionId, true);
        p.setSaved(true);
        p.setLifecycleStatus(advance(p.getLifecycleStatus(), CompetitionParticipation.LifecycleStatus.INTERESTED));
        participations.save(p);
        notifications.competitionEvent(userId, ActivityEventType.COMPETITION_SAVED, competitionId,
                "Competition saved", "\"" + event.getTitle() + "\" is saved.", "/competitions.html");
        return card(userId, event);
    }

    @Transactional
    public CompetitionDtos.EventCard join(Long userId, Long competitionId) {
        CompetitionEvent event = event(competitionId);
        ensureRegistrationOpen(event);
        CompetitionParticipation p = participation(userId, competitionId, true);
        p.setLifecycleStatus(advance(p.getLifecycleStatus(), CompetitionParticipation.LifecycleStatus.REGISTERED));
        participations.save(p);
        notifications.competitionEvent(userId, ActivityEventType.COMPETITION_JOINED, competitionId,
                "Competition joined", "You registered interest in \"" + event.getTitle() + "\".", "/competitions.html");
        return card(userId, event);
    }

    @Transactional
    public void leave(Long userId, Long competitionId) {
        CompetitionParticipation p = participation(userId, competitionId, false);
        if (p == null || p.getLifecycleStatus() == CompetitionParticipation.LifecycleStatus.SUBMITTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Submitted competitions cannot be left.");
        }
        p.setLifecycleStatus(CompetitionParticipation.LifecycleStatus.CANCELLED);
        participations.save(p);
        notifications.competitionEvent(userId, ActivityEventType.COMPETITION_LEFT, competitionId,
                "Competition left", "Competition participation was cancelled.", "/competitions.html");
    }

    @Transactional
    public CompetitionDtos.TeamView createTeam(Long userId, Long competitionId, CompetitionDtos.TeamRequest request) {
        CompetitionEvent event = event(competitionId);
        CompetitionParticipation p = participation(userId, competitionId, true);
        if (p.getTeamId() != null) return teamView(event, team(p.getTeamId()));
        CompetitionTeam team = new CompetitionTeam();
        team.setCompetitionId(competitionId);
        team.setOwnerId(userId);
        team.setName(required(request.name(), "Team name", 120));
        team = teams.save(team);
        CompetitionTeamMember lead = new CompetitionTeamMember();
        lead.setTeamId(team.getId());
        lead.setUserId(userId);
        lead.setRole(CompetitionTeamMember.Role.TEAM_LEAD);
        members.save(lead);
        p.setTeamId(team.getId());
        p.setLifecycleStatus(advance(p.getLifecycleStatus(), CompetitionParticipation.LifecycleStatus.TEAM_FORMING));
        participations.save(p);
        notifications.competitionEvent(userId, ActivityEventType.COMPETITION_TEAM_CREATED, team.getId(),
                "Competition team created", "\"" + team.getName() + "\" was created.", "/competitions.html");
        return teamView(event, team);
    }

    @Transactional
    public CompetitionDtos.InvitationView invite(Long userId, Long competitionId, Long teamId, CompetitionDtos.InviteRequest request) {
        CompetitionEvent event = event(competitionId);
        CompetitionTeam team = teamForCompetition(competitionId, teamId);
        requireLead(userId, team);
        Long invitee = request.studentUserId();
        if (invitee == null || invitee.equals(userId) || !userRepository.existsById(invitee)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invite an existing different student.");
        }
        validateTeamCapacity(event, teamId, 1);
        CompetitionTeamInvitation invitation = invitations.findByTeamIdAndInviteeUserIdAndStatus(teamId, invitee, CompetitionTeamInvitation.Status.PENDING)
                .orElseGet(CompetitionTeamInvitation::new);
        invitation.setTeamId(teamId);
        invitation.setInviterUserId(userId);
        invitation.setInviteeUserId(invitee);
        invitation.setStatus(CompetitionTeamInvitation.Status.PENDING);
        invitation = invitations.save(invitation);
        notifications.competitionEvent(invitee, ActivityEventType.COMPETITION_INVITATION_SENT, teamId,
                "Competition team invitation", "You were invited to \"" + team.getName() + "\" for " + event.getTitle() + ".", "/competitions.html");
        return invitationView(invitation);
    }

    @Transactional
    public CompetitionDtos.TeamView respondToInvite(Long userId, Long invitationId, boolean accept) {
        CompetitionTeamInvitation invitation = invitations.findByIdAndInviteeUserId(invitationId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invitation not found."));
        if (invitation.getStatus() != CompetitionTeamInvitation.Status.PENDING) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invitation is already closed.");
        }
        CompetitionTeam team = team(invitation.getTeamId());
        CompetitionEvent event = event(team.getCompetitionId());
        if (!accept) {
            invitation.setStatus(CompetitionTeamInvitation.Status.REJECTED);
            invitations.save(invitation);
            return teamView(event, team);
        }
        validateTeamCapacity(event, team.getId(), 1);
        invitation.setStatus(CompetitionTeamInvitation.Status.ACCEPTED);
        invitations.save(invitation);
        CompetitionTeamMember member = members.findByTeamIdAndUserId(team.getId(), userId).orElseGet(CompetitionTeamMember::new);
        member.setTeamId(team.getId());
        member.setUserId(userId);
        member.setRole(CompetitionTeamMember.Role.OTHER);
        member.setStatus(CompetitionTeamMember.Status.ACTIVE);
        members.save(member);
        CompetitionParticipation p = participation(userId, event.getId(), true);
        p.setTeamId(team.getId());
        p.setLifecycleStatus(advance(p.getLifecycleStatus(), CompetitionParticipation.LifecycleStatus.TEAM_FORMING));
        participations.save(p);
        notifications.competitionEvent(userId, ActivityEventType.COMPETITION_INVITATION_ACCEPTED, team.getId(),
                "Competition team joined", "You joined \"" + team.getName() + "\".", "/competitions.html");
        return teamView(event, team);
    }

    @Transactional
    public CompetitionDtos.InvitationView cancelInvite(Long userId, Long competitionId, Long teamId, Long invitationId) {
        CompetitionTeam team = teamForCompetition(competitionId, teamId);
        requireLead(userId, team);
        CompetitionTeamInvitation invitation = invitations.findById(invitationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invitation not found."));
        if (!invitation.getTeamId().equals(teamId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invitation does not belong to this team.");
        }
        if (invitation.getStatus() != CompetitionTeamInvitation.Status.PENDING) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only pending invitations can be cancelled.");
        }
        invitation.setStatus(CompetitionTeamInvitation.Status.CANCELLED);
        return invitationView(invitations.save(invitation));
    }

    @Transactional
    public CompetitionDtos.ProblemView selectProblem(Long userId, Long competitionId, Long problemId) {
        CompetitionProblemStatement problem = problems.findByCompetitionIdAndId(competitionId, problemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Problem statement not found."));
        CompetitionParticipation p = participation(userId, competitionId, true);
        if (p.getTeamId() != null) requireMember(userId, team(p.getTeamId()));
        p.setProblemStatementId(problemId);
        p.setLifecycleStatus(advance(p.getLifecycleStatus(), CompetitionParticipation.LifecycleStatus.PROBLEM_SELECTED));
        participations.save(p);
        if (p.getProjectId() != null) {
            PortfolioProject project = projectRepository.findById(p.getProjectId()).orElse(null);
            if (project != null) {
                project.setCompetitionProblemStatementId(problemId);
                project.setProblem(problem.getDescription());
                projectRepository.save(project);
            }
        }
        notifications.competitionEvent(userId, ActivityEventType.COMPETITION_PROBLEM_SELECTED, competitionId,
                "Competition problem selected", "\"" + problem.getTitle() + "\" was selected.", "/competitions.html");
        return problemView(problem, true);
    }

    @Transactional
    public PortfolioDtos.ProjectView createWorkspace(Long userId, Long competitionId, CompetitionDtos.WorkspaceCreateRequest request) {
        CompetitionEvent event = event(competitionId);
        CompetitionParticipation p = participation(userId, competitionId, true);
        if (p.getTeamId() != null) requireLead(userId, team(p.getTeamId()));
        if (p.getProjectId() != null) return portfolioService.get(userId, p.getProjectId());
        CompetitionProblemStatement problem = p.getProblemStatementId() == null ? null
                : problems.findById(p.getProblemStatementId()).orElse(null);
        String title = has(request == null ? null : request.projectTitle()) ? request.projectTitle() : event.getTitle() + " Workspace";
        PortfolioDtos.ProjectView created = portfolioService.create(userId, new PortfolioDtos.ProjectRequest(
                title,
                event.getDescription(),
                problem == null ? null : problem.getDescription(),
                null,
                null,
                merge(event.getTechnologies(), event.getSkills()),
                PortfolioProject.Category.HACKATHON,
                PortfolioProject.WorkspaceCategory.HACKATHON,
                PortfolioProject.Lifecycle.PLANNING,
                "Competition participant",
                null,
                null,
                null,
                null,
                event.getStartDate(),
                null,
                event.getSubmissionDeadline(),
                PortfolioProject.Status.IN_PROGRESS,
                false,
                false,
                true,
                competitionId,
                p.getTeamId(),
                p.getProblemStatementId(),
                mvpFrom(problem, event, "MUST"),
                mvpFrom(problem, event, "SHOULD"),
                List.of("Demo polish", "Future scope notes")
        ));
        p.setProjectId(created.id());
        p.setLifecycleStatus(advance(p.getLifecycleStatus(), CompetitionParticipation.LifecycleStatus.PLANNING));
        participations.save(p);
        seedWorkspace(userId, created.id(), event, problem);
        notifications.competitionEvent(userId, ActivityEventType.COMPETITION_WORKSPACE_CREATED, created.id(),
                "Competition workspace created", "\"" + title + "\" is linked to " + event.getTitle() + ".", "/project-workspace.html");
        return portfolioService.get(userId, created.id());
    }

    @Transactional(readOnly = true)
    public CompetitionDtos.ReadinessView readiness(Long userId, Long competitionId) {
        CompetitionParticipation p = participation(userId, competitionId, false);
        CompetitionEvent event = event(competitionId);
        List<CompetitionDtos.ChecklistItem> items = new ArrayList<>();
        items.add(new CompetitionDtos.ChecklistItem("REGISTRATION", "Competition joined", p != null && p.getLifecycleStatus().ordinal() >= CompetitionParticipation.LifecycleStatus.REGISTERED.ordinal(), "participation"));
        items.add(new CompetitionDtos.ChecklistItem("TEAM", "Team information complete", teamReady(event, p), "team records"));
        items.add(new CompetitionDtos.ChecklistItem("PROBLEM", "Problem selected", p != null && p.getProblemStatementId() != null, "problem statement"));
        items.add(new CompetitionDtos.ChecklistItem("MVP", "MVP scope planned", projectHasMvp(userId, p), "project workspace"));
        items.add(new CompetitionDtos.ChecklistItem("DEVELOPMENT", "Implementation progress recorded", projectProgress(userId, p) > 0, "project tasks"));
        items.add(new CompetitionDtos.ChecklistItem("TESTING", "Passing test evidence exists", testsPassed(userId, p), "project tests"));
        items.add(new CompetitionDtos.ChecklistItem("DOCUMENTATION", "README/documentation drafted", documentationReady(userId, p), "project documentation"));
        items.add(new CompetitionDtos.ChecklistItem("DEMO", "Demo evidence exists", demoReady(userId, p), "deployment/live URL"));
        items.add(new CompetitionDtos.ChecklistItem("SUBMISSION", "Submission recorded", p != null && p.getSubmittedAt() != null, "submission workspace"));
        for (String req : event.getSubmissionRequirements()) {
            items.add(customRequirement(req, userId, p));
        }
        long done = items.stream().filter(CompetitionDtos.ChecklistItem::complete).count();
        int score = items.isEmpty() ? 0 : (int) Math.round(done * 100.0 / items.size());
        String state = readinessState(p, items, score);
        List<String> explanation = items.stream()
                .map(i -> i.label() + ": " + (i.complete() ? "complete from " : "pending; source ") + i.source())
                .toList();
        return new CompetitionDtos.ReadinessView(score, state, items, explanation);
    }

    @Transactional
    public CompetitionDtos.SubmissionView submit(Long userId, Long competitionId, CompetitionDtos.SubmissionRequest request) {
        if (request == null || !request.confirmed()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Explicit submission confirmation is required.");
        }
        CompetitionEvent event = event(competitionId);
        if (event.getSubmissionDeadline() != null && event.getSubmissionDeadline().isBefore(LocalDate.now()) && !event.isAllowLateSubmission()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Submission deadline has passed.");
        }
        CompetitionParticipation p = participation(userId, competitionId, false);
        if (p == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Join the competition before submitting.");
        if (p.getSubmittedAt() != null) throw new ApiException(HttpStatus.CONFLICT, "Submission already recorded.");
        CompetitionDtos.ReadinessView readiness = readiness(userId, competitionId);
        boolean mandatoryMissing = readiness.checklist().stream()
                .filter(i -> Set.of("REGISTRATION", "TEAM", "PROBLEM", "MVP").contains(i.key()))
                .anyMatch(i -> !i.complete());
        if (mandatoryMissing) throw new ApiException(HttpStatus.BAD_REQUEST, "Mandatory submission requirements are incomplete.");
        p.setSubmissionUrl(validateUrl(request.submissionUrl(), "Submission URL"));
        p.setRepositoryUrl(validateUrl(request.repositoryUrl(), "Repository URL"));
        p.setDemoUrl(validateUrl(request.demoUrl(), "Demo URL"));
        p.setPresentationUrl(validateUrl(request.presentationUrl(), "Presentation URL"));
        p.setVideoUrl(validateUrl(request.videoUrl(), "Video URL"));
        p.setNotes(trim(request.notes(), 4000));
        p.setSubmittedAt(LocalDateTime.now());
        p.setLifecycleStatus(CompetitionParticipation.LifecycleStatus.SUBMITTED);
        p = participations.save(p);
        notifications.competitionEvent(userId, ActivityEventType.COMPETITION_SUBMITTED, competitionId,
                "Competition submission recorded", "Submission was recorded for \"" + event.getTitle() + "\".", "/competitions.html");
        return submissionView(p);
    }

    @Transactional(readOnly = true)
    public CompetitionDtos.AiResponse aiCoach(Long userId, Long competitionId, CompetitionDtos.AiRequest request) {
        CompetitionEvent event = event(competitionId);
        CompetitionParticipation p = participation(userId, competitionId, false);
        CompetitionProblemStatement problem = p == null || p.getProblemStatementId() == null ? null : problems.findById(p.getProblemStatementId()).orElse(null);
        String mode = request == null || request.mode() == null ? "COPILOT" : request.mode().toUpperCase(Locale.ROOT);
        String fallback = fallbackAi(mode, event, problem, p, request == null ? null : request.durationMinutes(), request == null ? null : request.answer());
        if (aiProvider != null && aiProvider.isEnabled()) {
            try {
                String answer = aiProvider.generate(aiSystemPrompt(), aiContextPrompt(userId, event, problem, p, mode, request));
                return new CompetitionDtos.AiResponse(mode, answer, true);
            } catch (RuntimeException ignored) {
                return new CompetitionDtos.AiResponse(mode, fallback, false);
            }
        }
        return new CompetitionDtos.AiResponse(mode, fallback, false);
    }

    @Transactional(readOnly = true)
    public CompetitionDtos.IdeasResponse ideas(Long userId, Long competitionId, Long problemId) {
        CompetitionEvent event = event(competitionId);
        CompetitionProblemStatement problem = problemId == null ? null : problems.findByCompetitionIdAndId(competitionId, problemId).orElse(null);
        return new CompetitionDtos.IdeasResponse(false, fallbackIdeas(event, problem));
    }

    @Transactional
    public List<PortfolioDtos.TaskView> acceptMvp(Long userId, Long competitionId, CompetitionDtos.AcceptMvpRequest request) {
        CompetitionParticipation p = participation(userId, competitionId, false);
        if (p == null || p.getProjectId() == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Create a project workspace first.");
        if (p.getTeamId() != null) requireLead(userId, team(p.getTeamId()));
        List<PortfolioDtos.TaskRequest> tasks = request == null || request.tasks() == null ? defaultMvpTasks(event(competitionId), null) : request.tasks();
        return workspaceService.acceptSuggestedTasks(userId, p.getProjectId(), new PortfolioDtos.AcceptSuggestedTasksRequest(tasks));
    }

    private void seedWorkspace(Long userId, Long projectId, CompetitionEvent event, CompetitionProblemStatement problem) {
        workspaceService.saveMilestone(userId, projectId, null, new PortfolioDtos.MilestoneRequest("Problem and MVP locked", "Select a problem and freeze must-have scope.", ProjectMilestone.Status.IN_PROGRESS, event.getProblemSelectionDeadline()));
        workspaceService.saveMilestone(userId, projectId, null, new PortfolioDtos.MilestoneRequest("Submission package ready", "README, demo, links, and review checklist complete.", ProjectMilestone.Status.NOT_STARTED, event.getSubmissionDeadline()));
        List<String> requirements = problem == null ? event.getSubmissionRequirements() : merge(problem.getRequirements(), problem.getSubmissionRequirements());
        for (String requirement : requirements) {
            workspaceService.saveRequirement(userId, projectId, null, new PortfolioDtos.RequirementRequest(requirement, "Competition requirement from stored event data.", ProjectRequirement.Priority.HIGH, ProjectRequirement.Status.TODO));
        }
        for (PortfolioDtos.TaskRequest task : defaultMvpTasks(event, problem)) {
            workspaceService.saveTask(userId, projectId, null, task);
        }
        workspaceService.saveTest(userId, projectId, null, new PortfolioDtos.TestItemRequest(ProjectTestItem.Category.E2E, "Demo flow smoke test", ProjectTestItem.Status.TODO, "Record actual evidence before marking pass."));
        workspaceService.saveDocumentation(userId, projectId, new PortfolioDtos.DocumentationRequest(ProjectDocumentation.Section.OVERVIEW, "Draft README from actual project facts. Review before saving final submission copy."));
    }

    private List<PortfolioDtos.TaskRequest> defaultMvpTasks(CompetitionEvent event, CompetitionProblemStatement problem) {
        String target = problem == null ? event.getTitle() : problem.getTitle();
        return List.of(
                CompetitionDtos.task("Confirm competition rules", "Review only stored rules and official link before building.", ProjectTask.Priority.HIGH),
                CompetitionDtos.task("Define MVP for " + target, "Split must-have, should-have, and nice-to-have scope.", ProjectTask.Priority.CRITICAL),
                CompetitionDtos.task("Build core demo path", "Implement the smallest end-to-end workflow that demonstrates the selected solution.", ProjectTask.Priority.CRITICAL),
                CompetitionDtos.task("Add test evidence", "Record unit, API, smoke, or manual checks in the project testing tab.", ProjectTask.Priority.HIGH),
                CompetitionDtos.task("Prepare README and pitch", "Write documentation and presentation notes based on implemented features only.", ProjectTask.Priority.HIGH)
        );
    }

    private String fallbackAi(String mode, CompetitionEvent event, CompetitionProblemStatement problem, CompetitionParticipation p, Integer duration, String answer) {
        String target = problem == null ? event.getTitle() : problem.getTitle();
        return switch (mode) {
            case "DEMO_COACH" -> "AI-generated demo plan for " + target + " (" + (duration == null ? 5 : duration) + " min): 0:00 problem, 0:45 solution, 1:30 implemented demo, 3:30 architecture and risks, 4:30 next steps. Use only features already in your workspace.";
            case "PITCH" -> "AI-generated pitch draft: We are solving \"" + target + "\" with a focused MVP. Explain the user problem, the implemented workflow, the stack you actually used, and the evidence you have from tests or demo links.";
            case "JUDGE_QUESTIONS" -> "AI-generated preparation questions: Technical: what tradeoffs did you make? Architecture: how do modules communicate? AI: what data is sent to AI? Security: what secrets are excluded? Scalability: where are bottlenecks? Future scope: what would you build next?";
            case "ANSWER_COACH" -> "AI-generated answer feedback: Structure is " + (has(answer) ? "reviewable" : "missing") + ". Tie every claim to the stored project context and avoid unsupported impact or performance metrics.";
            case "PROBLEM_ANALYZER" -> "AI-generated analysis: summarize the problem, identify target users from the statement, keep the MVP small, list technical risks, and avoid inventing organizer rules.";
            default -> "AI-generated competition guidance: lock the problem, reduce MVP scope, complete one demo path, record tests, prepare README and pitch, then submit only after the checklist is complete.";
        };
    }

    private String aiSystemPrompt() {
        return "You are StudentOS-AI Competition Copilot. Use only supplied competition, problem, team, project, task, testing, deadline and deployment context. Do not fabricate rules, deadlines, submissions, tests, deployments, GitHub repositories, team members, metrics or project features.";
    }

    private String aiContextPrompt(Long userId, CompetitionEvent event, CompetitionProblemStatement problem, CompetitionParticipation p, String mode, CompetitionDtos.AiRequest request) {
        PortfolioDtos.WorkspaceOverview overview = p == null || p.getProjectId() == null ? null : workspaceService.overview(userId, p.getProjectId());
        return """
                Mode: %s
                Question: %s
                Competition: %s
                Organizer: %s
                Type: %s
                Source: %s
                Registration deadline: %s
                Submission deadline: %s
                Rules: %s
                Problem: %s
                Problem requirements: %s
                Participation status: %s
                Team id exists: %s
                Project id exists: %s
                Project progress: %s
                Test stats: %s
                Demo readiness: %s
                Student answer for coaching: %s
                Label speculative planning text as AI-generated preparation.
                """.formatted(mode, request == null ? null : request.question(), event.getTitle(), event.getOrganizer(),
                event.getEventType(), event.getDataSource(), event.getRegistrationDeadline(), event.getSubmissionDeadline(),
                event.getRules(), problem == null ? null : problem.getTitle(), problem == null ? List.of() : problem.getRequirements(),
                p == null ? null : p.getLifecycleStatus(), p != null && p.getTeamId() != null, p != null && p.getProjectId() != null,
                overview == null ? null : overview.progress(), overview == null ? null : overview.testStats(),
                overview == null ? null : overview.demoReadiness(), request == null ? null : request.answer());
    }

    private CompetitionDtos.ChecklistItem customRequirement(String requirement, Long userId, CompetitionParticipation p) {
        String key = requirement == null ? "CUSTOM" : requirement.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
        String text = requirement == null ? "Custom requirement" : requirement;
        boolean complete = switch (key) {
            case "README", "DOCUMENTATION" -> documentationReady(userId, p);
            case "DEMO_URL" -> demoReady(userId, p);
            case "GITHUB_REPOSITORY", "SOURCE_CODE" -> githubReady(userId, p);
            case "PITCH_DECK", "PRESENTATION" -> p != null && has(p.getPresentationUrl());
            case "VIDEO" -> p != null && has(p.getVideoUrl());
            default -> false;
        };
        return new CompetitionDtos.ChecklistItem(key, text, complete, "custom competition requirement");
    }

    private boolean teamReady(CompetitionEvent event, CompetitionParticipation p) {
        if (event.getMaxTeamSize() == null && event.getMinTeamSize() == null) return true;
        if (p == null || p.getTeamId() == null) return false;
        long count = members.countByTeamIdAndStatus(p.getTeamId(), CompetitionTeamMember.Status.ACTIVE);
        return (event.getMinTeamSize() == null || count >= event.getMinTeamSize())
                && (event.getMaxTeamSize() == null || count <= event.getMaxTeamSize());
    }

    private boolean projectHasMvp(Long userId, CompetitionParticipation p) {
        PortfolioDtos.WorkspaceOverview overview = overview(userId, p);
        return overview != null && !overview.project().mvpMustHave().isEmpty();
    }

    private int projectProgress(Long userId, CompetitionParticipation p) {
        PortfolioDtos.WorkspaceOverview overview = overview(userId, p);
        return overview == null ? 0 : overview.progress();
    }

    private boolean testsPassed(Long userId, CompetitionParticipation p) {
        PortfolioDtos.WorkspaceOverview overview = overview(userId, p);
        return overview != null && overview.testStats().passed() > 0 && overview.testStats().failed() == 0;
    }

    private boolean documentationReady(Long userId, CompetitionParticipation p) {
        if (p == null || p.getProjectId() == null) return false;
        return workspaceService.documentation(userId, p.getProjectId()).stream().anyMatch(d -> has(d.content()));
    }

    private boolean demoReady(Long userId, CompetitionParticipation p) {
        PortfolioDtos.WorkspaceOverview overview = overview(userId, p);
        return (p != null && has(p.getDemoUrl())) || (overview != null && (has(overview.project().liveUrl()) || overview.demoReadiness() >= 6));
    }

    private boolean githubReady(Long userId, CompetitionParticipation p) {
        PortfolioDtos.WorkspaceOverview overview = overview(userId, p);
        return (p != null && has(p.getRepositoryUrl())) || (overview != null && has(overview.project().githubUrl()));
    }

    private PortfolioDtos.WorkspaceOverview overview(Long userId, CompetitionParticipation p) {
        if (p == null || p.getProjectId() == null) return null;
        try {
            return workspaceService.overview(userId, p.getProjectId());
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private String readinessState(CompetitionParticipation p, List<CompetitionDtos.ChecklistItem> items, int score) {
        if (p != null && p.getSubmittedAt() != null) return "SUBMITTED";
        boolean mandatoryMissing = items.stream().filter(i -> Set.of("REGISTRATION", "TEAM", "PROBLEM", "MVP").contains(i.key())).anyMatch(i -> !i.complete());
        if (mandatoryMissing && score == 0) return "NOT_STARTED";
        if (mandatoryMissing) return "PLANNING";
        if (score >= 90) return "READY";
        if (score >= 70) return "ALMOST_READY";
        return "IN_PROGRESS";
    }

    private CompetitionDtos.TeamView teamView(CompetitionEvent event, CompetitionTeam team) {
        List<CompetitionTeamMember> rows = members.findByTeamIdOrderByRoleAscJoinedAtAsc(team.getId());
        Set<String> skills = new LinkedHashSet<>();
        for (CompetitionTeamMember member : rows) {
            profileRepository.findByUserId(member.getUserId()).ifPresent(profile -> skills.addAll(profile.getSkills()));
        }
        List<String> missing = event.getSkills().stream()
                .filter(required -> skills.stream().noneMatch(skill -> skill.equalsIgnoreCase(required)))
                .toList();
        Map<String, String> coverage = coverage(event, rows, skills);
        List<String> recommendations = missing.isEmpty() ? List.of("Team skill coverage is based on profile skills already stored in StudentOS.")
                : List.of("Consider adding coverage for: " + String.join(", ", missing));
        return new CompetitionDtos.TeamView(team.getId(), team.getName(), team.getOwnerId(),
                rows.stream().map(this::memberView).toList(),
                (int) rows.stream().filter(m -> m.getStatus() == CompetitionTeamMember.Status.ACTIVE).count(),
                event.getMinTeamSize(), event.getMaxTeamSize(), recommendations, coverage);
    }

    private Map<String, String> coverage(CompetitionEvent event, List<CompetitionTeamMember> rows, Set<String> skills) {
        Map<String, String> result = new LinkedHashMap<>();
        putCoverage(result, "Backend", event, rows, skills, Set.of("BACKEND"), Set.of("java", "spring", "node", "api", "backend"));
        putCoverage(result, "Frontend", event, rows, skills, Set.of("FRONTEND"), Set.of("react", "html", "css", "frontend", "ui"));
        putCoverage(result, "AI", event, rows, skills, Set.of("AI_ENGINEER"), Set.of("ai", "ml", "machine learning", "python"));
        putCoverage(result, "Data", event, rows, skills, Set.of("DATA"), Set.of("sql", "data", "analytics"));
        putCoverage(result, "Design", event, rows, skills, Set.of("DESIGNER"), Set.of("figma", "design", "ux"));
        putCoverage(result, "Testing", event, rows, skills, Set.of("TESTER"), Set.of("test", "qa"));
        putCoverage(result, "Presentation", event, rows, skills, Set.of("PRESENTER"), Set.of("presentation", "pitch"));
        return result;
    }

    private void putCoverage(Map<String, String> result, String label, CompetitionEvent event, List<CompetitionTeamMember> rows, Set<String> skills, Set<String> roles, Set<String> needles) {
        boolean required = event.getSkills().stream().anyMatch(s -> needles.stream().anyMatch(n -> s.toLowerCase(Locale.ROOT).contains(n)))
                || event.getTechnologies().stream().anyMatch(s -> needles.stream().anyMatch(n -> s.toLowerCase(Locale.ROOT).contains(n)));
        if (!required) return;
        boolean roleCovered = rows.stream().anyMatch(m -> roles.contains(m.getRole().name()));
        boolean skillCovered = skills.stream().anyMatch(s -> needles.stream().anyMatch(n -> s.toLowerCase(Locale.ROOT).contains(n)));
        result.put(label, roleCovered && skillCovered ? "COVERED" : roleCovered || skillCovered ? "PARTIALLY_COVERED" : "MISSING");
    }

    private void validateTeamCapacity(CompetitionEvent event, Long teamId, int newMembers) {
        if (event.getMaxTeamSize() == null) return;
        long active = members.countByTeamIdAndStatus(teamId, CompetitionTeamMember.Status.ACTIVE);
        if (active + newMembers > event.getMaxTeamSize()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Team maximum size is " + event.getMaxTeamSize() + ".");
        }
    }

    private void requireLead(Long userId, CompetitionTeam team) {
        CompetitionTeamMember member = requireMember(userId, team);
        if (member.getRole() != CompetitionTeamMember.Role.TEAM_LEAD && !team.getOwnerId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the team lead can manage this team.");
        }
    }

    private CompetitionTeamMember requireMember(Long userId, CompetitionTeam team) {
        return members.findByTeamIdAndUserId(team.getId(), userId)
                .filter(m -> m.getStatus() == CompetitionTeamMember.Status.ACTIVE)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "You are not a member of this competition team."));
    }

    private void ensureRegistrationOpen(CompetitionEvent event) {
        if (event.getRegistrationDeadline() != null && event.getRegistrationDeadline().isBefore(LocalDate.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Registration deadline has passed.");
        }
    }

    private CompetitionParticipation participation(Long userId, Long competitionId, boolean create) {
        return participations.findByUserIdAndCompetitionId(userId, competitionId).orElseGet(() -> {
            if (!create) return null;
            CompetitionParticipation p = new CompetitionParticipation();
            p.setUserId(userId);
            p.setCompetitionId(competitionId);
            return p;
        });
    }

    private CompetitionParticipation.LifecycleStatus advance(CompetitionParticipation.LifecycleStatus current, CompetitionParticipation.LifecycleStatus target) {
        if (current == null || current == CompetitionParticipation.LifecycleStatus.CANCELLED) return target;
        return current.ordinal() >= target.ordinal() ? current : target;
    }

    private CompetitionDtos.EventCard card(Long userId, CompetitionEvent event) {
        CompetitionParticipation p = userId == null ? null : participation(userId, event.getId(), false);
        return new CompetitionDtos.EventCard(event.getId(), event.getTitle(), event.getOrganizer(), event.getEventType(),
                event.getDataSource(), event.getStartDate(), event.getRegistrationDeadline(), event.getSubmissionDeadline(),
                event.getLocation(), event.getMode(), event.getEligibility(), event.getMinTeamSize(), event.getMaxTeamSize(),
                event.getSkills(), event.getStatus(), deadlineState(event.getSubmissionDeadline()), days(event.getSubmissionDeadline()),
                p != null && p.isSaved(), p == null ? null : p.getLifecycleStatus());
    }

    private CompetitionDtos.ProblemView problemView(CompetitionProblemStatement p, boolean selected) {
        return new CompetitionDtos.ProblemView(p.getId(), p.getTitle(), p.getDescription(), p.getCategory(), p.getDifficulty(),
                p.getRequirements(), p.getConstraintsText(), p.getSubmissionRequirements(), selected);
    }

    private CompetitionDtos.MemberView memberView(CompetitionTeamMember m) {
        return new CompetitionDtos.MemberView(m.getId(), m.getUserId(), m.getRole(), m.getStatus(), m.getJoinedAt());
    }

    private CompetitionDtos.InvitationView invitationView(CompetitionTeamInvitation i) {
        return new CompetitionDtos.InvitationView(i.getId(), i.getTeamId(), i.getInviterUserId(), i.getInviteeUserId(), i.getStatus(), i.getCreatedAt());
    }

    private CompetitionDtos.SubmissionView submissionView(CompetitionParticipation p) {
        return new CompetitionDtos.SubmissionView(p.getSubmittedAt(), p.getSubmissionUrl(), p.getRepositoryUrl(), p.getDemoUrl(), p.getPresentationUrl(), p.getVideoUrl(), p.getNotes());
    }

    private Map<String, LocalDate> timeline(CompetitionEvent e) {
        Map<String, LocalDate> map = new LinkedHashMap<>();
        if (e.getRegistrationDeadline() != null) map.put("Registration Deadline", e.getRegistrationDeadline());
        if (e.getTeamFormationDeadline() != null) map.put("Team Formation Deadline", e.getTeamFormationDeadline());
        if (e.getProblemSelectionDeadline() != null) map.put("Problem Selection Deadline", e.getProblemSelectionDeadline());
        if (e.getSubmissionDeadline() != null) map.put("Submission Deadline", e.getSubmissionDeadline());
        if (e.getDemoDate() != null) map.put("Demo Date", e.getDemoDate());
        if (e.getResultDate() != null) map.put("Result Date", e.getResultDate());
        return map;
    }

    private String deadlineState(LocalDate deadline) {
        if (deadline == null) return "UPCOMING";
        long days = ChronoUnit.DAYS.between(LocalDate.now(), deadline);
        if (days < 0) return "OVERDUE";
        if (days == 0) return "TODAY";
        if (days <= 3) return "DUE_SOON";
        return "UPCOMING";
    }

    private Long days(LocalDate date) {
        return date == null ? null : ChronoUnit.DAYS.between(LocalDate.now(), date);
    }

    private CompetitionEvent event(Long id) {
        return events.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Competition not found."));
    }

    private CompetitionTeam team(Long id) {
        return teams.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Team not found."));
    }

    private CompetitionTeam teamForCompetition(Long competitionId, Long teamId) {
        return teams.findByCompetitionIdAndId(competitionId, teamId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Team not found."));
    }

    private void apply(CompetitionEvent event, CompetitionDtos.EventRequest r, boolean existing) {
        if (r == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Competition data is required.");
        if (r.minTeamSize() != null && r.maxTeamSize() != null && r.minTeamSize() > r.maxTeamSize()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Minimum team size cannot exceed maximum team size.");
        }
        event.setTitle(required(r.title(), "Competition title", 200));
        event.setOrganizer(trim(r.organizer(), 180));
        event.setDescription(trim(r.description(), 8000));
        event.setEventType(r.eventType() == null ? CompetitionEvent.EventType.HACKATHON : r.eventType());
        event.setStatus(r.status() == null ? CompetitionEvent.Status.ACTIVE : r.status());
        event.setDataSource(r.dataSource() == null ? (existing ? event.getDataSource() : CompetitionEvent.DataSource.DATABASE) : r.dataSource());
        event.setStartDate(r.startDate());
        event.setRegistrationDeadline(r.registrationDeadline());
        event.setTeamFormationDeadline(r.teamFormationDeadline());
        event.setProblemSelectionDeadline(r.problemSelectionDeadline());
        event.setSubmissionDeadline(r.submissionDeadline());
        event.setDemoDate(r.demoDate());
        event.setResultDate(r.resultDate());
        event.setLocation(trim(r.location(), 180));
        event.setMode(r.mode() == null ? CompetitionEvent.Mode.UNKNOWN : r.mode());
        event.setEligibility(trim(r.eligibility(), 4000));
        event.setMinTeamSize(r.minTeamSize());
        event.setMaxTeamSize(r.maxTeamSize());
        event.setSkills(cleanList(r.skills(), 30));
        event.setTechnologies(cleanList(r.technologies(), 30));
        event.setPrizeInfo(trim(r.prizeInfo(), 4000));
        event.setOfficialUrl(validateUrl(r.officialUrl(), "Official URL"));
        event.setRules(trim(r.rules(), 6000));
        event.setTeamRequirements(trim(r.teamRequirements(), 4000));
        event.setTechnologyRequirements(trim(r.technologyRequirements(), 4000));
        event.setSubmissionRequirements(cleanList(r.submissionRequirements(), 30));
        event.setResources(cleanList(r.resources(), 30));
        event.setAllowLateSubmission(r.allowLateSubmission());
    }

    private List<CompetitionDtos.IdeaView> fallbackIdeas(CompetitionEvent event, CompetitionProblemStatement problem) {
        String target = problem == null ? event.getTitle() : problem.getTitle();
        return List.of(
                idea("Focused MVP", "Solve one high-value workflow for " + target, event.getTechnologies(), 80, 65, 55),
                idea("AI-assisted workflow", "Use AI only where it improves planning, review, or personalization.", merge(event.getTechnologies(), List.of("AI")), 65, 75, 70),
                idea("Evidence-first demo", "Prioritize tests, README, screenshots, and a reliable demo path.", event.getTechnologies(), 90, 55, 45)
        );
    }

    private CompetitionDtos.IdeaView idea(String title, String concept, List<String> tech, int feasibility, int innovation, int effort) {
        return new CompetitionDtos.IdeaView(title, concept,
                List.of("Core workflow", "Workspace tracking", "Demo-ready evidence"),
                tech, List.of("Clear scope", "Easy to demonstrate"), List.of("May need pruning near deadline"),
                effort >= 70 ? "HIGH" : effort >= 50 ? "MEDIUM" : "LOW",
                Map.of("technicalFeasibility", feasibility, "innovation", innovation, "implementationEffort", effort,
                        "careerRelevance", 70, "demoPotential", 80, "timeToBuild", Math.max(30, 100 - effort)));
    }

    private List<String> mvpFrom(CompetitionProblemStatement problem, CompetitionEvent event, String tier) {
        List<String> source = problem == null ? event.getSubmissionRequirements() : merge(problem.getRequirements(), problem.getSubmissionRequirements());
        if (source.isEmpty()) return tier.equals("MUST") ? List.of("Core demo workflow") : List.of();
        int limit = tier.equals("MUST") ? 3 : 5;
        return source.stream().limit(limit).toList();
    }

    private static List<String> merge(List<String> a, List<String> b) {
        LinkedHashSet<String> values = new LinkedHashSet<>();
        if (a != null) values.addAll(a);
        if (b != null) values.addAll(b);
        return values.stream().filter(CompetitionService::has).toList();
    }

    private static boolean contains(String value, String search) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(search);
    }

    private static boolean has(String value) {
        return value != null && !value.isBlank();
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

    private static List<String> cleanList(List<String> values, int max) {
        if (values == null) return List.of();
        return values.stream().filter(CompetitionService::has).map(v -> trim(v, 120))
                .distinct().limit(max).toList();
    }

    private static String validateUrl(String value, String label) {
        if (!has(value)) return null;
        String trimmed = trim(value, 500);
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
}
