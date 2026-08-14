package com.studentos.community.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "communities", indexes = {@Index(name = "idx_communities_category", columnList = "category"), @Index(name = "idx_communities_status", columnList = "status")})
public class Community {
    public enum Category { TECHNOLOGY, CAREER, PLACEMENT, CODING, AI, DATA_SCIENCE, ENTREPRENEURSHIP, GENERAL }
    public enum Visibility { PUBLIC, PRIVATE }
    public enum Status { ACTIVE, SUSPENDED, ARCHIVED }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 120) private String name;
    @Column(columnDefinition = "text") private String description;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Category category = Category.GENERAL;
    @Column(name = "created_by", nullable = false) private Long createdBy;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Visibility visibility = Visibility.PUBLIC;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Status status = Status.ACTIVE;
    @Column(columnDefinition = "text") private String rules;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private LocalDateTime createdAt;
    @UpdateTimestamp @Column(name = "updated_at") private LocalDateTime updatedAt;
    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public Visibility getVisibility() { return visibility; }
    public void setVisibility(Visibility visibility) { this.visibility = visibility; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public String getRules() { return rules; }
    public void setRules(String rules) { this.rules = rules; }
}
