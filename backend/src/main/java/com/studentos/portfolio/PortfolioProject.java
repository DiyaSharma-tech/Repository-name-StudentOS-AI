package com.studentos.portfolio;

import com.studentos.common.JsonListConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "portfolio_projects",
        indexes = {
                @Index(name = "idx_portfolio_projects_user", columnList = "user_id"),
                @Index(name = "idx_portfolio_projects_status", columnList = "status"),
                @Index(name = "idx_portfolio_projects_category", columnList = "category")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_portfolio_projects_user_github_repo",
                        columnNames = {"user_id", "github_owner", "github_repo"})
        })
public class PortfolioProject {

    public enum Status { PLANNED, IN_PROGRESS, COMPLETED, ARCHIVED }

    public enum Lifecycle { IDEA, PLANNING, DEVELOPMENT, TESTING, DEPLOYMENT, COMPLETED, ARCHIVED }

    public enum WorkspaceCategory { ACADEMIC, HACKATHON, PERSONAL, OPEN_SOURCE, STARTUP, PORTFOLIO, RESEARCH, OTHER }

    public enum Category {
        WEB_DEVELOPMENT,
        MOBILE_DEVELOPMENT,
        AI_ML,
        DATA_SCIENCE,
        BACKEND,
        FRONTEND,
        FULL_STACK,
        CYBERSECURITY,
        CLOUD,
        DEVOPS,
        ACADEMIC,
        HACKATHON,
        OPEN_SOURCE,
        OTHER
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "problem_statement", columnDefinition = "TEXT")
    private String problem;

    @Column(columnDefinition = "TEXT")
    private String solution;

    @Column(columnDefinition = "TEXT")
    private String outcome;

    @Convert(converter = JsonListConverter.class)
    @Column(columnDefinition = "json")
    private List<String> technologies = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category = Category.OTHER;

    @Column(length = 120)
    private String role;

    @Column(name = "github_url", length = 400)
    private String githubUrl;

    @Column(name = "live_url", length = 400)
    private String liveUrl;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.IN_PROGRESS;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Lifecycle lifecycle = Lifecycle.IDEA;

    @Enumerated(EnumType.STRING)
    @Column(name = "workspace_category", nullable = false, length = 30)
    private WorkspaceCategory workspaceCategory = WorkspaceCategory.PERSONAL;

    @Column(name = "target_users", columnDefinition = "TEXT")
    private String targetUsers;

    @Column(name = "target_role", length = 140)
    private String targetRole;

    @Column(name = "target_completion_date")
    private LocalDate targetCompletionDate;

    @Column(name = "hackathon_mode", nullable = false)
    private boolean hackathonMode;

    @Column(name = "competition_id")
    private Long competitionId;

    @Column(name = "competition_team_id")
    private Long competitionTeamId;

    @Column(name = "competition_problem_statement_id")
    private Long competitionProblemStatementId;

    @Convert(converter = JsonListConverter.class)
    @Column(name = "mvp_must_have", columnDefinition = "json")
    private List<String> mvpMustHave = new ArrayList<>();

    @Convert(converter = JsonListConverter.class)
    @Column(name = "mvp_should_have", columnDefinition = "json")
    private List<String> mvpShouldHave = new ArrayList<>();

    @Convert(converter = JsonListConverter.class)
    @Column(name = "mvp_nice_to_have", columnDefinition = "json")
    private List<String> mvpNiceToHave = new ArrayList<>();

    @Column(name = "demo_data", nullable = false)
    private boolean demoData;

    @Column(nullable = false)
    private boolean featured;

    @Column(name = "resume_selected", nullable = false)
    private boolean resumeSelected;

    @Column(name = "github_owner", length = 120)
    private String githubOwner;

    @Column(name = "github_repo", length = 160)
    private String githubRepo;

    @Column(name = "github_primary_language", length = 80)
    private String githubPrimaryLanguage;

    @Convert(converter = JsonListConverter.class)
    @Column(name = "github_topics", columnDefinition = "json")
    private List<String> githubTopics = new ArrayList<>();

    @Column(name = "github_stars")
    private Integer githubStars;

    @Column(name = "github_forks")
    private Integer githubForks;

    @Column(name = "github_created_at")
    private LocalDateTime githubCreatedAt;

    @Column(name = "github_updated_at")
    private LocalDateTime githubUpdatedAt;

    @Column(name = "github_readme_available")
    private boolean githubReadmeAvailable;

    @Column(name = "github_metadata_refreshed_at")
    private LocalDateTime githubMetadataRefreshedAt;

    @Column(name = "last_analysis", columnDefinition = "TEXT")
    private String lastAnalysis;

    @Column(name = "last_analyzed_at")
    private LocalDateTime lastAnalyzedAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getProblem() { return problem; }
    public void setProblem(String problem) { this.problem = problem; }
    public String getSolution() { return solution; }
    public void setSolution(String solution) { this.solution = solution; }
    public String getOutcome() { return outcome; }
    public void setOutcome(String outcome) { this.outcome = outcome; }
    public List<String> getTechnologies() { return technologies; }
    public void setTechnologies(List<String> technologies) { this.technologies = technologies; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getGithubUrl() { return githubUrl; }
    public void setGithubUrl(String githubUrl) { this.githubUrl = githubUrl; }
    public String getLiveUrl() { return liveUrl; }
    public void setLiveUrl(String liveUrl) { this.liveUrl = liveUrl; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public Lifecycle getLifecycle() { return lifecycle; }
    public void setLifecycle(Lifecycle lifecycle) { this.lifecycle = lifecycle; }
    public WorkspaceCategory getWorkspaceCategory() { return workspaceCategory; }
    public void setWorkspaceCategory(WorkspaceCategory workspaceCategory) { this.workspaceCategory = workspaceCategory; }
    public String getTargetUsers() { return targetUsers; }
    public void setTargetUsers(String targetUsers) { this.targetUsers = targetUsers; }
    public String getTargetRole() { return targetRole; }
    public void setTargetRole(String targetRole) { this.targetRole = targetRole; }
    public LocalDate getTargetCompletionDate() { return targetCompletionDate; }
    public void setTargetCompletionDate(LocalDate targetCompletionDate) { this.targetCompletionDate = targetCompletionDate; }
    public boolean isHackathonMode() { return hackathonMode; }
    public void setHackathonMode(boolean hackathonMode) { this.hackathonMode = hackathonMode; }
    public Long getCompetitionId() { return competitionId; }
    public void setCompetitionId(Long competitionId) { this.competitionId = competitionId; }
    public Long getCompetitionTeamId() { return competitionTeamId; }
    public void setCompetitionTeamId(Long competitionTeamId) { this.competitionTeamId = competitionTeamId; }
    public Long getCompetitionProblemStatementId() { return competitionProblemStatementId; }
    public void setCompetitionProblemStatementId(Long competitionProblemStatementId) { this.competitionProblemStatementId = competitionProblemStatementId; }
    public List<String> getMvpMustHave() { return mvpMustHave; }
    public void setMvpMustHave(List<String> mvpMustHave) { this.mvpMustHave = mvpMustHave; }
    public List<String> getMvpShouldHave() { return mvpShouldHave; }
    public void setMvpShouldHave(List<String> mvpShouldHave) { this.mvpShouldHave = mvpShouldHave; }
    public List<String> getMvpNiceToHave() { return mvpNiceToHave; }
    public void setMvpNiceToHave(List<String> mvpNiceToHave) { this.mvpNiceToHave = mvpNiceToHave; }
    public boolean isDemoData() { return demoData; }
    public void setDemoData(boolean demoData) { this.demoData = demoData; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public boolean isResumeSelected() { return resumeSelected; }
    public void setResumeSelected(boolean resumeSelected) { this.resumeSelected = resumeSelected; }
    public String getGithubOwner() { return githubOwner; }
    public void setGithubOwner(String githubOwner) { this.githubOwner = githubOwner; }
    public String getGithubRepo() { return githubRepo; }
    public void setGithubRepo(String githubRepo) { this.githubRepo = githubRepo; }
    public String getGithubPrimaryLanguage() { return githubPrimaryLanguage; }
    public void setGithubPrimaryLanguage(String githubPrimaryLanguage) { this.githubPrimaryLanguage = githubPrimaryLanguage; }
    public List<String> getGithubTopics() { return githubTopics; }
    public void setGithubTopics(List<String> githubTopics) { this.githubTopics = githubTopics; }
    public Integer getGithubStars() { return githubStars; }
    public void setGithubStars(Integer githubStars) { this.githubStars = githubStars; }
    public Integer getGithubForks() { return githubForks; }
    public void setGithubForks(Integer githubForks) { this.githubForks = githubForks; }
    public LocalDateTime getGithubCreatedAt() { return githubCreatedAt; }
    public void setGithubCreatedAt(LocalDateTime githubCreatedAt) { this.githubCreatedAt = githubCreatedAt; }
    public LocalDateTime getGithubUpdatedAt() { return githubUpdatedAt; }
    public void setGithubUpdatedAt(LocalDateTime githubUpdatedAt) { this.githubUpdatedAt = githubUpdatedAt; }
    public boolean isGithubReadmeAvailable() { return githubReadmeAvailable; }
    public void setGithubReadmeAvailable(boolean githubReadmeAvailable) { this.githubReadmeAvailable = githubReadmeAvailable; }
    public LocalDateTime getGithubMetadataRefreshedAt() { return githubMetadataRefreshedAt; }
    public void setGithubMetadataRefreshedAt(LocalDateTime githubMetadataRefreshedAt) { this.githubMetadataRefreshedAt = githubMetadataRefreshedAt; }
    public String getLastAnalysis() { return lastAnalysis; }
    public void setLastAnalysis(String lastAnalysis) { this.lastAnalysis = lastAnalysis; }
    public LocalDateTime getLastAnalyzedAt() { return lastAnalyzedAt; }
    public void setLastAnalyzedAt(LocalDateTime lastAnalyzedAt) { this.lastAnalyzedAt = lastAnalyzedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
