package com.studentos.opportunity.entity;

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

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A career opportunity in the marketplace (US-OPP-02). All personalized
 * behaviour (eligibility, match, saved/application state) is computed per
 * user - this row only holds the catalog facts.
 */
@Entity
@Table(name = "opportunities",
        indexes = {
                @Index(name = "idx_opportunities_type", columnList = "type"),
                @Index(name = "idx_opportunities_company", columnList = "company_id"),
                @Index(name = "idx_opportunities_status", columnList = "status"),
                @Index(name = "idx_opportunities_deadline", columnList = "application_deadline"),
                @Index(name = "idx_opportunities_location", columnList = "location"),
                @Index(name = "idx_opportunities_published", columnList = "published_at")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_opportunities_source_external_id",
                        columnNames = {"source", "source_opportunity_id"})
        })
public class Opportunity {

    public enum Type {
        JOB, FULL_TIME, PART_TIME, CONTRACT, INTERNSHIP, APPRENTICESHIP, FREELANCE, HACKATHON,
        COMPETITION, SCHOLARSHIP, CERTIFICATION, OTHER
    }

    public enum Status { ACTIVE, CLOSED, EXPIRED, DRAFT, ARCHIVED }

    public enum Source { INTERNAL, ADMIN, EXTERNAL_API, IMPORTED, DEMO, PARTNER }

    public enum EmploymentType { FULL_TIME, PART_TIME, CONTRACT, TEMPORARY }

    public enum ExperienceLevel { FRESHER, ENTRY, JUNIOR, MID, SENIOR }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type = Type.JOB;

    @Column(name = "company_id")
    private Long companyId;

    @Column(length = 150)
    private String role;

    @Column(length = 150)
    private String location;

    @Column(nullable = false)
    private boolean remote;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type")
    private EmploymentType employmentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "experience_level")
    private ExperienceLevel experienceLevel;

    @Column(name = "salary_min", precision = 12, scale = 2)
    private BigDecimal salaryMin;

    @Column(name = "salary_max", precision = 12, scale = 2)
    private BigDecimal salaryMax;

    @Column(length = 10, nullable = false)
    private String currency = "INR";

    @Column(name = "application_url", length = 500)
    private String applicationUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Source source = Source.INTERNAL;

    @Column(name = "source_opportunity_id", length = 200)
    private String sourceOpportunityId;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "application_deadline")
    private LocalDateTime applicationDeadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.DRAFT;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /** Effective status: ACTIVE rows whose deadline has passed surface as EXPIRED. */
    public Status effectiveStatus(LocalDateTime now) {
        if (status == Status.ACTIVE && applicationDeadline != null
                && applicationDeadline.isBefore(now)) {
            return Status.EXPIRED;
        }
        return status;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
    public Long getCompanyId() { return companyId; }
    public void setCompanyId(Long companyId) { this.companyId = companyId; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public boolean isRemote() { return remote; }
    public void setRemote(boolean remote) { this.remote = remote; }
    public EmploymentType getEmploymentType() { return employmentType; }
    public void setEmploymentType(EmploymentType employmentType) { this.employmentType = employmentType; }
    public ExperienceLevel getExperienceLevel() { return experienceLevel; }
    public void setExperienceLevel(ExperienceLevel experienceLevel) { this.experienceLevel = experienceLevel; }
    public BigDecimal getSalaryMin() { return salaryMin; }
    public void setSalaryMin(BigDecimal salaryMin) { this.salaryMin = salaryMin; }
    public BigDecimal getSalaryMax() { return salaryMax; }
    public void setSalaryMax(BigDecimal salaryMax) { this.salaryMax = salaryMax; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getApplicationUrl() { return applicationUrl; }
    public void setApplicationUrl(String applicationUrl) { this.applicationUrl = applicationUrl; }
    public Source getSource() { return source; }
    public void setSource(Source source) { this.source = source; }
    public String getSourceOpportunityId() { return sourceOpportunityId; }
    public void setSourceOpportunityId(String sourceOpportunityId) { this.sourceOpportunityId = sourceOpportunityId; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public LocalDateTime getApplicationDeadline() { return applicationDeadline; }
    public void setApplicationDeadline(LocalDateTime applicationDeadline) { this.applicationDeadline = applicationDeadline; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
