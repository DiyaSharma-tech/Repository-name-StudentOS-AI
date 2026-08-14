package com.studentos.portfolio;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "project_documentation",
        uniqueConstraints = @UniqueConstraint(name = "uk_project_docs_section", columnNames = {"project_id", "section"}))
public class ProjectDocumentation {
    public enum Section { OVERVIEW, FEATURES, ARCHITECTURE, INSTALLATION, API, DATABASE, TESTING, DEPLOYMENT, FUTURE_SCOPE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "project_id", nullable = false)
    private Long projectId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private Section section;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;
    @CreationTimestamp @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    @UpdateTimestamp @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Section getSection() { return section; }
    public void setSection(Section section) { this.section = section; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
