package com.studentos.portfolio;

import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class PortfolioController {

    private final PortfolioService service;
    private final ProjectWorkspaceService workspaceService;

    public PortfolioController(PortfolioService service, ProjectWorkspaceService workspaceService) {
        this.service = service;
        this.workspaceService = workspaceService;
    }

    @GetMapping
    public ApiResponse<PortfolioDtos.PortfolioResponse> list(@AuthenticationPrincipal UserPrincipal principal,
                                                             @RequestParam(required = false) String q,
                                                             @RequestParam(required = false) String technology,
                                                             @RequestParam(required = false) PortfolioProject.Category category,
                                                             @RequestParam(required = false) PortfolioProject.Status status) {
        return ApiResponse.success(service.list(principal.id(), q, technology, category, status));
    }

    @GetMapping("/{id}")
    public ApiResponse<PortfolioDtos.ProjectView> get(@AuthenticationPrincipal UserPrincipal principal,
                                                      @PathVariable Long id) {
        return ApiResponse.success(service.get(principal.id(), id));
    }

    @PostMapping
    public ApiResponse<PortfolioDtos.ProjectView> create(@AuthenticationPrincipal UserPrincipal principal,
                                                         @Valid @RequestBody PortfolioDtos.ProjectRequest request) {
        return ApiResponse.success(service.create(principal.id(), request));
    }

    @PatchMapping("/{id}")
    public ApiResponse<PortfolioDtos.ProjectView> update(@AuthenticationPrincipal UserPrincipal principal,
                                                         @PathVariable Long id,
                                                         @Valid @RequestBody PortfolioDtos.ProjectRequest request) {
        return ApiResponse.success(service.update(principal.id(), id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal UserPrincipal principal,
                                    @PathVariable Long id) {
        service.delete(principal.id(), id);
        return ApiResponse.successMessage("Project deleted.");
    }

    @PostMapping("/{id}/featured")
    public ApiResponse<PortfolioDtos.ProjectView> featured(@AuthenticationPrincipal UserPrincipal principal,
                                                           @PathVariable Long id,
                                                           @RequestParam boolean value) {
        return ApiResponse.success(service.setFeatured(principal.id(), id, value));
    }

    @PostMapping("/{id}/archive")
    public ApiResponse<PortfolioDtos.ProjectView> archive(@AuthenticationPrincipal UserPrincipal principal,
                                                          @PathVariable Long id) {
        return ApiResponse.success(service.archive(principal.id(), id));
    }

    @PostMapping("/{id}/analyze")
    public ApiResponse<PortfolioDtos.ProjectView> analyze(@AuthenticationPrincipal UserPrincipal principal,
                                                          @PathVariable Long id) {
        return ApiResponse.success(service.analyze(principal.id(), id));
    }

    @PostMapping("/github/import")
    public ApiResponse<PortfolioDtos.ProjectView> importRepository(@AuthenticationPrincipal UserPrincipal principal,
                                                                   @Valid @RequestBody PortfolioDtos.ImportRequest request) {
        return ApiResponse.success(service.importRepository(principal.id(), request.githubUrl()));
    }

    @PostMapping("/{id}/github/refresh")
    public ApiResponse<PortfolioDtos.ProjectView> refresh(@AuthenticationPrincipal UserPrincipal principal,
                                                          @PathVariable Long id) {
        return ApiResponse.success(service.refresh(principal.id(), id));
    }

    @GetMapping("/github/status")
    public ApiResponse<PortfolioDtos.GitHubStatus> githubStatus(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.githubStatus(principal.id()));
    }

    @GetMapping("/github/repositories")
    public ApiResponse<List<PortfolioDtos.RepositoryView>> repositories(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.repositories(principal.id()));
    }

    @PostMapping("/ideas")
    public ApiResponse<PortfolioDtos.ProjectIdeasResponse> ideas(@AuthenticationPrincipal UserPrincipal principal,
                                                                 @RequestBody(required = false) PortfolioDtos.ProjectIdeaRequest request) {
        return ApiResponse.success(service.ideas(principal.id(), request == null ? null : request.prompt()));
    }

    @GetMapping("/{id}/workspace")
    public ApiResponse<PortfolioDtos.WorkspaceOverview> workspace(@AuthenticationPrincipal UserPrincipal principal,
                                                                  @PathVariable Long id) {
        return ApiResponse.success(workspaceService.overview(principal.id(), id));
    }

    @GetMapping("/{id}/tasks")
    public ApiResponse<List<PortfolioDtos.TaskView>> tasks(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(workspaceService.tasks(principal.id(), id));
    }

    @PostMapping("/{id}/tasks")
    public ApiResponse<PortfolioDtos.TaskView> createTask(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                          @RequestBody PortfolioDtos.TaskRequest request) {
        return ApiResponse.success(workspaceService.saveTask(principal.id(), id, null, request));
    }

    @PatchMapping("/{id}/tasks/{taskId}")
    public ApiResponse<PortfolioDtos.TaskView> updateTask(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                          @PathVariable Long taskId, @RequestBody PortfolioDtos.TaskRequest request) {
        return ApiResponse.success(workspaceService.saveTask(principal.id(), id, taskId, request));
    }

    @DeleteMapping("/{id}/tasks/{taskId}")
    public ApiResponse<Void> deleteTask(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id, @PathVariable Long taskId) {
        workspaceService.deleteTask(principal.id(), id, taskId);
        return ApiResponse.successMessage("Task deleted.");
    }

    @GetMapping("/{id}/milestones")
    public ApiResponse<List<PortfolioDtos.ProjectMilestoneView>> milestones(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(workspaceService.milestones(principal.id(), id));
    }

    @PostMapping("/{id}/milestones")
    public ApiResponse<PortfolioDtos.ProjectMilestoneView> createMilestone(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                           @RequestBody PortfolioDtos.MilestoneRequest request) {
        return ApiResponse.success(workspaceService.saveMilestone(principal.id(), id, null, request));
    }

    @PatchMapping("/{id}/milestones/{milestoneId}")
    public ApiResponse<PortfolioDtos.ProjectMilestoneView> updateMilestone(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                           @PathVariable Long milestoneId, @RequestBody PortfolioDtos.MilestoneRequest request) {
        return ApiResponse.success(workspaceService.saveMilestone(principal.id(), id, milestoneId, request));
    }

    @GetMapping("/{id}/requirements")
    public ApiResponse<List<PortfolioDtos.RequirementView>> requirements(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(workspaceService.requirements(principal.id(), id));
    }

    @PostMapping("/{id}/requirements")
    public ApiResponse<PortfolioDtos.RequirementView> createRequirement(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                        @RequestBody PortfolioDtos.RequirementRequest request) {
        return ApiResponse.success(workspaceService.saveRequirement(principal.id(), id, null, request));
    }

    @PatchMapping("/{id}/requirements/{requirementId}")
    public ApiResponse<PortfolioDtos.RequirementView> updateRequirement(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                        @PathVariable Long requirementId, @RequestBody PortfolioDtos.RequirementRequest request) {
        return ApiResponse.success(workspaceService.saveRequirement(principal.id(), id, requirementId, request));
    }

    @GetMapping("/{id}/features")
    public ApiResponse<List<PortfolioDtos.FeatureView>> features(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(workspaceService.features(principal.id(), id));
    }

    @PostMapping("/{id}/features")
    public ApiResponse<PortfolioDtos.FeatureView> createFeature(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                @RequestBody PortfolioDtos.FeatureRequest request) {
        return ApiResponse.success(workspaceService.saveFeature(principal.id(), id, null, request));
    }

    @PatchMapping("/{id}/features/{featureId}")
    public ApiResponse<PortfolioDtos.FeatureView> updateFeature(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                @PathVariable Long featureId, @RequestBody PortfolioDtos.FeatureRequest request) {
        return ApiResponse.success(workspaceService.saveFeature(principal.id(), id, featureId, request));
    }

    @GetMapping("/{id}/documentation")
    public ApiResponse<List<PortfolioDtos.DocumentationView>> documentation(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(workspaceService.documentation(principal.id(), id));
    }

    @PostMapping("/{id}/documentation")
    public ApiResponse<PortfolioDtos.DocumentationView> saveDocumentation(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                          @RequestBody PortfolioDtos.DocumentationRequest request) {
        return ApiResponse.success(workspaceService.saveDocumentation(principal.id(), id, request));
    }

    @GetMapping("/{id}/tests")
    public ApiResponse<List<PortfolioDtos.TestItemView>> tests(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(workspaceService.tests(principal.id(), id));
    }

    @PostMapping("/{id}/tests")
    public ApiResponse<PortfolioDtos.TestItemView> createTest(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                              @RequestBody PortfolioDtos.TestItemRequest request) {
        return ApiResponse.success(workspaceService.saveTest(principal.id(), id, null, request));
    }

    @PatchMapping("/{id}/tests/{testId}")
    public ApiResponse<PortfolioDtos.TestItemView> updateTest(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                              @PathVariable Long testId, @RequestBody PortfolioDtos.TestItemRequest request) {
        return ApiResponse.success(workspaceService.saveTest(principal.id(), id, testId, request));
    }

    @GetMapping("/{id}/deployments")
    public ApiResponse<List<PortfolioDtos.DeploymentView>> deployments(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(workspaceService.deployments(principal.id(), id));
    }

    @PostMapping("/{id}/deployments")
    public ApiResponse<PortfolioDtos.DeploymentView> createDeployment(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                      @RequestBody PortfolioDtos.DeploymentRequest request) {
        return ApiResponse.success(workspaceService.saveDeployment(principal.id(), id, null, request));
    }

    @PatchMapping("/{id}/deployments/{deploymentId}")
    public ApiResponse<PortfolioDtos.DeploymentView> updateDeployment(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                      @PathVariable Long deploymentId, @RequestBody PortfolioDtos.DeploymentRequest request) {
        return ApiResponse.success(workspaceService.saveDeployment(principal.id(), id, deploymentId, request));
    }

    @GetMapping("/{id}/team")
    public ApiResponse<List<PortfolioDtos.TeamMemberView>> team(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(workspaceService.team(principal.id(), id));
    }

    @PostMapping("/{id}/team")
    public ApiResponse<PortfolioDtos.TeamMemberView> addTeamMember(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                   @RequestBody PortfolioDtos.TeamMemberRequest request) {
        return ApiResponse.success(workspaceService.addTeamMember(principal.id(), id, request));
    }

    @PostMapping("/{id}/ai-plan")
    public ApiResponse<PortfolioDtos.AiPlanResponse> aiPlan(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                            @RequestBody(required = false) PortfolioDtos.AiPlanRequest request) {
        return ApiResponse.success(workspaceService.aiPlan(principal.id(), id, request));
    }

    @PostMapping("/{id}/ai-plan/tasks/accept")
    public ApiResponse<List<PortfolioDtos.TaskView>> acceptSuggestedTasks(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                          @RequestBody(required = false) PortfolioDtos.AcceptSuggestedTasksRequest request) {
        return ApiResponse.success(workspaceService.acceptSuggestedTasks(principal.id(), id, request));
    }

    @PostMapping("/{id}/convert-to-portfolio")
    public ApiResponse<PortfolioDtos.ProjectView> convertToPortfolio(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(workspaceService.convertToPortfolio(principal.id(), id));
    }

    @PostMapping("/{id}/add-to-resume")
    public ApiResponse<PortfolioDtos.ProjectView> addToResume(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(workspaceService.addToResume(principal.id(), id));
    }
}
