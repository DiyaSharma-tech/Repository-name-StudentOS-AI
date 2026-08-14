package com.studentos.portfolio;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "project_deployments", indexes = @Index(name = "idx_project_deployments_project", columnList = "project_id"))
public class ProjectDeployment {
    public enum Environment { DEVELOPMENT, STAGING, PRODUCTION }
    public enum Status { NOT_DEPLOYED, DEPLOYING, DEPLOYED, FAILED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "project_id", nullable = false)
    private Long projectId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private Environment environment = Environment.DEVELOPMENT;
    @Column(length = 120)
    private String platform;
    @Column(name = "deployment_url", length = 400)
    private String deploymentUrl;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private Status status = Status.NOT_DEPLOYED;
    @Column(name = "last_deployment_at")
    private LocalDateTime lastDeploymentAt;
    @Column(columnDefinition = "TEXT")
    private String notes;
    @CreationTimestamp @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    @UpdateTimestamp @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Environment getEnvironment() { return environment; }
    public void setEnvironment(Environment environment) { this.environment = environment; }
    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }
    public String getDeploymentUrl() { return deploymentUrl; }
    public void setDeploymentUrl(String deploymentUrl) { this.deploymentUrl = deploymentUrl; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public LocalDateTime getLastDeploymentAt() { return lastDeploymentAt; }
    public void setLastDeploymentAt(LocalDateTime lastDeploymentAt) { this.lastDeploymentAt = lastDeploymentAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
