package com.studentos.competition;

import jakarta.persistence.Column;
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

import java.time.LocalDateTime;

@Entity
@Table(name = "competition_participations",
        indexes = {
                @Index(name = "idx_competition_participations_user", columnList = "user_id"),
                @Index(name = "idx_competition_participations_competition", columnList = "competition_id"),
                @Index(name = "idx_competition_participations_status", columnList = "lifecycle_status")
        },
        uniqueConstraints = @UniqueConstraint(name = "uk_competition_participation_user_event", columnNames = {"user_id", "competition_id"}))
public class CompetitionParticipation {
    public enum LifecycleStatus {
        DISCOVERED, INTERESTED, REGISTERED, TEAM_FORMING, PROBLEM_SELECTED, PLANNING, DEVELOPMENT,
        TESTING, SUBMISSION_READY, SUBMITTED, RESULT_PENDING, COMPLETED, CANCELLED
    }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false)
    private Long userId;
    @Column(name = "competition_id", nullable = false)
    private Long competitionId;
    @Enumerated(EnumType.STRING)
    @Column(name = "lifecycle_status", nullable = false, length = 40)
    private LifecycleStatus lifecycleStatus = LifecycleStatus.INTERESTED;
    @Column(nullable = false)
    private boolean saved;
    @Column(name = "team_id")
    private Long teamId;
    @Column(name = "project_id")
    private Long projectId;
    @Column(name = "problem_statement_id")
    private Long problemStatementId;
    @Column(name = "submission_url", length = 500)
    private String submissionUrl;
    @Column(name = "repository_url", length = 500)
    private String repositoryUrl;
    @Column(name = "demo_url", length = 500)
    private String demoUrl;
    @Column(name = "presentation_url", length = 500)
    private String presentationUrl;
    @Column(name = "video_url", length = 500)
    private String videoUrl;
    @Column(columnDefinition = "TEXT")
    private String notes;
    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getCompetitionId() { return competitionId; }
    public void setCompetitionId(Long competitionId) { this.competitionId = competitionId; }
    public LifecycleStatus getLifecycleStatus() { return lifecycleStatus; }
    public void setLifecycleStatus(LifecycleStatus lifecycleStatus) { this.lifecycleStatus = lifecycleStatus; }
    public boolean isSaved() { return saved; }
    public void setSaved(boolean saved) { this.saved = saved; }
    public Long getTeamId() { return teamId; }
    public void setTeamId(Long teamId) { this.teamId = teamId; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getProblemStatementId() { return problemStatementId; }
    public void setProblemStatementId(Long problemStatementId) { this.problemStatementId = problemStatementId; }
    public String getSubmissionUrl() { return submissionUrl; }
    public void setSubmissionUrl(String submissionUrl) { this.submissionUrl = submissionUrl; }
    public String getRepositoryUrl() { return repositoryUrl; }
    public void setRepositoryUrl(String repositoryUrl) { this.repositoryUrl = repositoryUrl; }
    public String getDemoUrl() { return demoUrl; }
    public void setDemoUrl(String demoUrl) { this.demoUrl = demoUrl; }
    public String getPresentationUrl() { return presentationUrl; }
    public void setPresentationUrl(String presentationUrl) { this.presentationUrl = presentationUrl; }
    public String getVideoUrl() { return videoUrl; }
    public void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
