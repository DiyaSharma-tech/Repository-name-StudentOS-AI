package com.studentos.placement.entity;

import com.studentos.common.JsonListConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Configurable company-level eligibility requirements. A drive may override
 * any of these on its own row (drive-level requirements win when set).
 * Null fields mean "no requirement" - they are never checked.
 */
@Entity
@Table(name = "company_requirements")
public class CompanyRequirement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "company_id", nullable = false)
    private Long companyId;

    @Column(name = "minimum_cgpa", precision = 4, scale = 2)
    private BigDecimal minimumCgpa;

    @Column(name = "maximum_backlogs")
    private Integer maximumBacklogs;

    @Column(name = "required_degree")
    private String requiredDegree;

    @Column(name = "required_branch")
    private String requiredBranch;

    @Column(name = "minimum_experience", precision = 4, scale = 1)
    private BigDecimal minimumExperience;

    @Convert(converter = JsonListConverter.class)
    @Column(name = "required_skills", columnDefinition = "json")
    private List<String> requiredSkills = new ArrayList<>();

    @Convert(converter = JsonListConverter.class)
    @Column(name = "preferred_skills", columnDefinition = "json")
    private List<String> preferredSkills = new ArrayList<>();

    @Column(name = "graduation_year")
    private Integer graduationYear;

    private String location;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCompanyId() { return companyId; }
    public void setCompanyId(Long companyId) { this.companyId = companyId; }
    public BigDecimal getMinimumCgpa() { return minimumCgpa; }
    public void setMinimumCgpa(BigDecimal minimumCgpa) { this.minimumCgpa = minimumCgpa; }
    public Integer getMaximumBacklogs() { return maximumBacklogs; }
    public void setMaximumBacklogs(Integer maximumBacklogs) { this.maximumBacklogs = maximumBacklogs; }
    public String getRequiredDegree() { return requiredDegree; }
    public void setRequiredDegree(String requiredDegree) { this.requiredDegree = requiredDegree; }
    public String getRequiredBranch() { return requiredBranch; }
    public void setRequiredBranch(String requiredBranch) { this.requiredBranch = requiredBranch; }
    public BigDecimal getMinimumExperience() { return minimumExperience; }
    public void setMinimumExperience(BigDecimal minimumExperience) { this.minimumExperience = minimumExperience; }
    public List<String> getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(List<String> requiredSkills) { this.requiredSkills = requiredSkills; }
    public List<String> getPreferredSkills() { return preferredSkills; }
    public void setPreferredSkills(List<String> preferredSkills) { this.preferredSkills = preferredSkills; }
    public Integer getGraduationYear() { return graduationYear; }
    public void setGraduationYear(Integer graduationYear) { this.graduationYear = graduationYear; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
