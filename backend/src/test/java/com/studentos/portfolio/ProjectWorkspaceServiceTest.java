package com.studentos.portfolio;

import com.studentos.common.ApiException;
import com.studentos.notification.EventNotificationService;
import com.studentos.profile.ProfileRepository;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeProject;
import com.studentos.resume.ResumeProjectRepository;
import com.studentos.resume.ResumeRepository;
import com.studentos.xp.XpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectWorkspaceServiceTest {

    @Mock private PortfolioProjectRepository projectRepository;
    @Mock private ProjectTaskRepository taskRepository;
    @Mock private ProjectMilestoneRepository milestoneRepository;
    @Mock private ProjectRequirementRepository requirementRepository;
    @Mock private ProjectFeatureRepository featureRepository;
    @Mock private ProjectDocumentationRepository documentationRepository;
    @Mock private ProjectTestItemRepository testRepository;
    @Mock private ProjectDeploymentRepository deploymentRepository;
    @Mock private ProjectTeamMemberRepository teamRepository;
    @Mock private PortfolioService portfolioService;
    @Mock private ProfileRepository profileRepository;
    @Mock private ResumeRepository resumeRepository;
    @Mock private ResumeProjectRepository resumeProjectRepository;
    @Mock private EventNotificationService notifications;
    @Mock private XpService xpService;

    private ProjectWorkspaceService service;

    @BeforeEach
    void setup() {
        service = new ProjectWorkspaceService(projectRepository, taskRepository, milestoneRepository,
                requirementRepository, featureRepository, documentationRepository, testRepository,
                deploymentRepository, teamRepository, portfolioService, profileRepository, resumeRepository,
                resumeProjectRepository, notifications, xpService, null);
    }

    @Test
    void overviewCalculatesProgressDeadlineAndBlockedHealth() {
        PortfolioProject project = project(1L, 7L);
        project.setTargetCompletionDate(LocalDate.now().plusDays(2));
        ProjectTask done = task(1L, ProjectTask.Status.COMPLETED);
        ProjectTask blocked = task(2L, ProjectTask.Status.BLOCKED);
        when(projectRepository.findByUserIdAndId(7L, 1L)).thenReturn(Optional.of(project));
        when(taskRepository.findByProjectIdOrderByStatusAscPriorityDescUpdatedAtDesc(1L)).thenReturn(List.of(done, blocked));
        when(milestoneRepository.findByProjectIdOrderByTargetDateAscIdAsc(1L)).thenReturn(List.of());
        when(testRepository.countByProjectId(1L)).thenReturn(0L);
        when(testRepository.countByProjectIdAndStatus(eq(1L), any())).thenReturn(0L);
        when(portfolioService.get(7L, 1L)).thenReturn(null);

        PortfolioDtos.WorkspaceOverview overview = service.overview(7L, 1L);

        assertEquals(50, overview.progress());
        assertEquals("DUE_SOON", overview.deadlineStatus());
        assertEquals("BLOCKED", overview.health());
    }

    @Test
    void completingTaskUpdatesStatusAndAwardsXp() {
        PortfolioProject project = project(1L, 7L);
        ProjectTask existing = task(9L, ProjectTask.Status.IN_PROGRESS);
        when(projectRepository.findByUserIdAndId(7L, 1L)).thenReturn(Optional.of(project));
        when(taskRepository.findByProjectIdAndId(1L, 9L)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(ProjectTask.class))).thenAnswer(inv -> inv.getArgument(0));

        PortfolioDtos.TaskView view = service.saveTask(7L, 1L, 9L,
                new PortfolioDtos.TaskRequest("Implement REST API", "Build endpoints", ProjectTask.Status.COMPLETED,
                        ProjectTask.Priority.HIGH, 60, null, null, null));

        assertEquals(ProjectTask.Status.COMPLETED, view.status());
        assertNotNull(view.completedAt());
        verify(xpService).awardProjectTaskCompleted(7L, 9L);
    }

    @Test
    void crossUserProjectAccessIsRejected() {
        when(projectRepository.findByUserIdAndId(7L, 99L)).thenReturn(Optional.empty());
        when(teamRepository.findByProjectIdAndMemberUserId(99L, 7L)).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> service.tasks(7L, 99L));
    }

    @Test
    void deploymentRejectsUnsafeUrl() {
        PortfolioProject project = project(1L, 7L);
        when(projectRepository.findByUserIdAndId(7L, 1L)).thenReturn(Optional.of(project));

        assertThrows(ApiException.class, () -> service.saveDeployment(7L, 1L, null,
                new PortfolioDtos.DeploymentRequest(ProjectDeployment.Environment.PRODUCTION, "Vercel",
                        "javascript:alert(1)", ProjectDeployment.Status.DEPLOYED, null, null)));
    }

    @Test
    void aiPlanningFallsBackWithoutProvider() {
        PortfolioProject project = project(1L, 7L);
        when(projectRepository.findByUserIdAndId(7L, 1L)).thenReturn(Optional.of(project));

        PortfolioDtos.AiPlanResponse response = service.aiPlan(7L, 1L, new PortfolioDtos.AiPlanRequest("TASKS", "Break it down"));

        assertFalse(response.aiUsed());
        assertFalse(response.suggestedTasks().isEmpty());
    }

    @Test
    void acceptingAiSuggestionsCreatesSelectedTasks() {
        PortfolioProject project = project(1L, 7L);
        when(projectRepository.findByUserIdAndId(7L, 1L)).thenReturn(Optional.of(project));
        when(taskRepository.save(any(ProjectTask.class))).thenAnswer(inv -> {
            ProjectTask task = inv.getArgument(0);
            task.setId(44L);
            return task;
        });

        List<PortfolioDtos.TaskView> created = service.acceptSuggestedTasks(7L, 1L,
                new PortfolioDtos.AcceptSuggestedTasksRequest(List.of(
                        new PortfolioDtos.TaskRequest("Build demo flow", "Create the walkthrough", ProjectTask.Status.TODO,
                                ProjectTask.Priority.HIGH, 60, null, null, null))));

        assertEquals(1, created.size());
        assertEquals("Build demo flow", created.get(0).title());
        verify(taskRepository).save(any(ProjectTask.class));
    }

    @Test
    void addToResumeUpsertsRealResumeProject() {
        PortfolioProject project = project(1L, 7L);
        project.setGithubUrl("https://github.com/student/workspace");
        project.setLiveUrl("https://demo.example.com");
        Resume resume = new Resume();
        resume.setId(5L);
        resume.setUserId(7L);
        when(projectRepository.findByUserIdAndId(7L, 1L)).thenReturn(Optional.of(project));
        when(projectRepository.save(project)).thenReturn(project);
        when(resumeRepository.findFirstByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(7L)).thenReturn(Optional.of(resume));
        when(resumeProjectRepository.findByResumeIdOrderByDisplayOrderAsc(5L)).thenReturn(List.of());
        when(resumeProjectRepository.findFirstByResumeIdAndNameIgnoreCase(5L, "Hackathon Workspace")).thenReturn(Optional.empty());
        when(portfolioService.get(7L, 1L)).thenReturn(null);

        service.addToResume(7L, 1L);

        verify(resumeProjectRepository).save(argThat(saved ->
                saved.getResumeId().equals(5L)
                        && saved.getName().equals("Hackathon Workspace")
                        && saved.getGithubUrl().equals("https://github.com/student/workspace")
                        && saved.getLiveUrl().equals("https://demo.example.com")));
    }

    @Test
    void teamMemberCannotConvertOwnerProjectToPortfolio() {
        when(projectRepository.findByUserIdAndId(8L, 1L)).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> service.convertToPortfolio(8L, 1L));

        verify(projectRepository, never()).save(any(PortfolioProject.class));
        verifyNoInteractions(notifications);
    }

    @Test
    void teamMemberCannotAddOwnerProjectToTheirResume() {
        when(projectRepository.findByUserIdAndId(8L, 1L)).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> service.addToResume(8L, 1L));

        verify(projectRepository, never()).save(any(PortfolioProject.class));
        verifyNoInteractions(resumeRepository, resumeProjectRepository);
    }

    private PortfolioProject project(Long id, Long userId) {
        PortfolioProject p = new PortfolioProject();
        p.setId(id);
        p.setUserId(userId);
        p.setTitle("Hackathon Workspace");
        p.setDescription("Build a working product demo.");
        p.setTechnologies(List.of("Java", "Spring Boot"));
        p.setLifecycle(PortfolioProject.Lifecycle.DEVELOPMENT);
        return p;
    }

    private ProjectTask task(Long id, ProjectTask.Status status) {
        ProjectTask task = new ProjectTask();
        task.setId(id);
        task.setProjectId(1L);
        task.setTitle("Task " + id);
        task.setStatus(status);
        return task;
    }
}
