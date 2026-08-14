package com.studentos.portfolio;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "project_test_items", indexes = @Index(name = "idx_project_tests_project", columnList = "project_id"))
public class ProjectTestItem {
    public enum Category { UNIT, INTEGRATION, API, SECURITY, E2E, PERFORMANCE, UI }
    public enum Status { TODO, PASS, FAIL, BLOCKED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "project_id", nullable = false)
    private Long projectId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private Category category = Category.UNIT;
    @Column(nullable = false, length = 180)
    private String title;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Status status = Status.TODO;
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
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
