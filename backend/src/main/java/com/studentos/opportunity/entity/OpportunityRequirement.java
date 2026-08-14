package com.studentos.opportunity.entity;

import com.studentos.common.JsonListConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Eligibility requirements for one opportunity (US-OPP-07). Only the fields
 * the source actually provides are populated - missing fields are simply
 * not checked by the eligibility engine.
 */
@Entity
@Table(name = "opportunity_requirements",
        indexes = {
                @Index(name = "idx_opportunity_requirements_opportunity", columnList = "opportunity_id")
        })
public class OpportunityRequirement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "opportunity_id", nullable = false, unique = true)
    private Long opportunityId;

    @Column(name = "minimum_cgpa", precision = 4, scale = 2)
    private BigDecimal minimumCgpa;

    @Column(name = "maximum_backlogs")
    private Integer maximumBacklogs;

    @Column(name = "required_degree", length = 100)
    private String requiredDegree;

    @Column(name = "required_branch", length = 50)
    private String requiredBranch;

    @Column(name = "graduation_year")
    private Integer graduationYear;

    @Column(name = "minimum_experience", precision = 4, scale = 1)
    private BigDecimal minimumExperience;

    @Convert(converter = JsonListConverter.class)
    @Column(name = "required_skills", columnDefinition = "json")
    private List<String> requiredSkills = new ArrayList<>();

    @Convert(converter = JsonListConverter.class)
    @Column(name = "preferred_skills", columnDefinition = "json")
    private List<String> preferredSkills = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public Long getOpportunityId() { return opportunityId; }
    public void setOpportunityId(Long opportunityId) { this.opportunityId = opportunityId; }
    public BigDecimal getMinimumCgpa() { return minimumCgpa; }
    public void setMinimumCgpa(BigDecimal minimumCgpa) { this.minimumCgpa = minimumCgpa; }
    public Integer getMaximumBacklogs() { return maximumBacklogs; }
    public void setMaximumBacklogs(Integer maximumBacklogs) { this.maximumBacklogs = maximumBacklogs; }
    public String getRequiredDegree() { return requiredDegree; }
    public void setRequiredDegree(String requiredDegree) { this.requiredDegree = requiredDegree; }
    public String getRequiredBranch() { return requiredBranch; }
    public void setRequiredBranch(String requiredBranch) { this.requiredBranch = requiredBranch; }
    public Integer getGraduationYear() { return graduationYear; }
    public void setGraduationYear(Integer graduationYear) { this.graduationYear = graduationYear; }
    public BigDecimal getMinimumExperience() { return minimumExperience; }
    public void setMinimumExperience(BigDecimal minimumExperience) { this.minimumExperience = minimumExperience; }
    public List<String> getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(List<String> requiredSkills) { this.requiredSkills = requiredSkills; }
    public List<String> getPreferredSkills() { return preferredSkills; }
    public void setPreferredSkills(List<String> preferredSkills) { this.preferredSkills = preferredSkills; }
}
