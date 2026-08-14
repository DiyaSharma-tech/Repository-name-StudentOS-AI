package com.studentos.portfolio;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class PortfolioDtos {
    private PortfolioDtos() {}

    public record ProjectRequest(
            @NotBlank @Size(max = 140) String title,
            @Size(max = 4000) String description,
            @Size(max = 1500) String problem,
            @Size(max = 1500) String solution,
            @Size(max = 1500) String outcome,
            List<String> technologies,
            PortfolioProject.Category category,
            PortfolioProject.WorkspaceCategory workspaceCategory,
            PortfolioProject.Lifecycle lifecycle,
            @Size(max = 120) String role,
            @Size(max = 2000) String targetUsers,
            @Size(max = 140) String targetRole,
            @Size(max = 400) String githubUrl,
            @Size(max = 400) String liveUrl,
            LocalDate startDate,
            LocalDate endDate,
            LocalDate targetCompletionDate,
            PortfolioProject.Status status,
            boolean featured,
            boolean resumeSelected,
            boolean hackathonMode,
            Long competitionId,
            Long competitionTeamId,
            Long competitionProblemStatementId,
            List<String> mvpMustHave,
            List<String> mvpShouldHave,
            List<String> mvpNiceToHave) {}

    public record ProjectView(
            Long id,
            String title,
            String description,
            String problem,
            String solution,
            String outcome,
            List<String> technologies,
            PortfolioProject.Category category,
            PortfolioProject.WorkspaceCategory workspaceCategory,
            PortfolioProject.Lifecycle lifecycle,
            String role,
            String targetUsers,
            String targetRole,
            String githubUrl,
            String liveUrl,
            LocalDate startDate,
            LocalDate endDate,
            LocalDate targetCompletionDate,
            PortfolioProject.Status status,
            boolean featured,
            boolean resumeSelected,
            boolean hackathonMode,
            Long competitionId,
            Long competitionTeamId,
            Long competitionProblemStatementId,
            List<String> mvpMustHave,
            List<String> mvpShouldHave,
            List<String> mvpNiceToHave,
            boolean demoData,
            GitHubMetadata github,
            Completeness completeness,
            String lastAnalysis,
            LocalDateTime lastAnalyzedAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {}

    public record GitHubMetadata(
            String owner,
            String repo,
            String primaryLanguage,
            List<String> topics,
            Integer stars,
            Integer forks,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            boolean readmeAvailable,
            LocalDateTime refreshedAt) {}

    public record Completeness(Integer score, List<String> strengths, List<String> missing) {}

    public record PortfolioSummary(
            long totalProjects,
            long completedProjects,
            long inProgressProjects,
            long featuredProjects,
            long githubConnectedProjects,
            long liveDemoProjects,
            Integer portfolioCompleteness,
            String insight,
            List<String> topTechnologies,
            Map<String, Long> projectsByCategory,
            Map<String, Long> projectsByTechnology,
            List<ProjectView> featured) {}

    public record PortfolioResponse(PortfolioSummary summary, List<ProjectView> projects) {}

    public record AnalyzeResponse(String analysis, boolean aiUsed, List<String> strengths, List<String> improvements, List<String> resumeSuggestions, List<String> interviewQuestions) {}

    public record ImportRequest(@NotBlank @Size(max = 400) String githubUrl) {}

    public record RepositoryView(String owner, String name, String fullName, String description, String htmlUrl,
                                 String primaryLanguage, List<String> topics, Integer stars, Integer forks,
                                 LocalDateTime createdAt, LocalDateTime updatedAt, boolean readmeAvailable) {}

    public record GitHubStatus(boolean connected, String username, String profileUrl, long importedRepositories,
                               boolean authenticatedApi, String message) {}

    public record ProjectIdeaRequest(String prompt) {}

    public record ProjectIdea(String title, String problem, List<String> features, List<String> recommendedStack,
                              List<String> skillsLearned, String difficulty, String estimatedEffort, String careerRelevance) {}

    public record ProjectIdeasResponse(boolean aiUsed, List<ProjectIdea> ideas) {}

    public record WorkspaceOverview(ProjectView project, Integer progress, String health, String deadlineStatus,
                                    Long daysRemaining, ProjectMilestoneView currentMilestone,
                                    TaskStats taskStats, TestStats testStats, Integer demoReadiness,
                                    List<String> demoChecklist) {}

    public record TaskStats(long total, long completed, long blocked, long inProgress) {}

    public record TestStats(long total, long passed, long failed, long blocked, long pending) {}

    public record TaskRequest(String title, String description, ProjectTask.Status status,
                              ProjectTask.Priority priority, Integer estimatedMinutes,
                              String assignee, Long milestoneId, Long dependsOnTaskId) {}

    public record TaskView(Long id, Long projectId, Long milestoneId, Long dependsOnTaskId, String title,
                           String description, ProjectTask.Status status, ProjectTask.Priority priority,
                           Integer estimatedMinutes, String assignee, LocalDateTime completedAt,
                           LocalDateTime createdAt, LocalDateTime updatedAt) {}

    public record MilestoneRequest(String title, String description, ProjectMilestone.Status status, LocalDate targetDate) {}

    public record ProjectMilestoneView(Long id, String title, String description, ProjectMilestone.Status status,
                                       LocalDate targetDate, LocalDateTime completedAt,
                                       LocalDateTime createdAt, LocalDateTime updatedAt) {}

    public record RequirementRequest(String title, String description, ProjectRequirement.Priority priority,
                                     ProjectRequirement.Status status) {}

    public record RequirementView(Long id, String title, String description, ProjectRequirement.Priority priority,
                                  ProjectRequirement.Status status, LocalDateTime createdAt, LocalDateTime updatedAt) {}

    public record FeatureRequest(String name, String description, ProjectFeature.Priority priority,
                                 ProjectFeature.Status status, String estimatedEffort) {}

    public record FeatureView(Long id, String name, String description, ProjectFeature.Priority priority,
                              ProjectFeature.Status status, String estimatedEffort,
                              LocalDateTime createdAt, LocalDateTime updatedAt) {}

    public record DocumentationRequest(ProjectDocumentation.Section section, String content) {}

    public record DocumentationView(Long id, ProjectDocumentation.Section section, String content,
                                    LocalDateTime createdAt, LocalDateTime updatedAt) {}

    public record TestItemRequest(ProjectTestItem.Category category, String title, ProjectTestItem.Status status, String notes) {}

    public record TestItemView(Long id, ProjectTestItem.Category category, String title, ProjectTestItem.Status status,
                               String notes, LocalDateTime createdAt, LocalDateTime updatedAt) {}

    public record DeploymentRequest(ProjectDeployment.Environment environment, String platform, String deploymentUrl,
                                    ProjectDeployment.Status status, LocalDateTime lastDeploymentAt, String notes) {}

    public record DeploymentView(Long id, ProjectDeployment.Environment environment, String platform, String deploymentUrl,
                                 ProjectDeployment.Status status, LocalDateTime lastDeploymentAt, String notes,
                                 LocalDateTime createdAt, LocalDateTime updatedAt) {}

    public record TeamMemberRequest(Long memberUserId, ProjectTeamMember.Role role) {}

    public record TeamMemberView(Long id, Long memberUserId, ProjectTeamMember.Role role, LocalDateTime joinedAt) {}

    public record AiPlanRequest(String mode, String question) {}

    public record AiPlanResponse(String mode, String answer, boolean aiUsed, List<TaskRequest> suggestedTasks) {}

    public record AcceptSuggestedTasksRequest(List<TaskRequest> tasks) {}
}
