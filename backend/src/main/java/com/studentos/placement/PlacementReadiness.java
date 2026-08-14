package com.studentos.placement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Persisted snapshot of the student's placement readiness. The placement
 * hub recomputes the score deterministically (PlacementReadinessService)
 * and upserts it here; the dashboard and AI Mentor read this table, so all
 * surfaces always agree on the same value.
 */
@Entity
@Table(name = "placement_readiness")
public class PlacementReadiness {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(nullable = false)
    private int overall;

    @Column(nullable = false)
    private int dsa;

    @Column(name = "core_cs", nullable = false)
    private int coreCs;

    @Column(name = "resume_score", nullable = false)
    private int resumeScore;

    @Column(nullable = false)
    private int interview;

    @Column(nullable = false)
    private int communication;

    // Part 10: deterministic readiness components (weighted in the service)
    @Column(name = "coding_score", nullable = false)
    private int codingScore;

    @Column(name = "skills_score", nullable = false)
    private int skillsScore;

    @Column(name = "roadmap_score", nullable = false)
    private int roadmapScore;

    @Column(name = "projects_score", nullable = false)
    private int projectsScore;

    @Column(name = "consistency_score", nullable = false)
    private int consistencyScore;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public int getOverall() { return overall; }
    public void setOverall(int overall) { this.overall = overall; }
    public int getDsa() { return dsa; }
    public void setDsa(int dsa) { this.dsa = dsa; }
    public int getCoreCs() { return coreCs; }
    public void setCoreCs(int coreCs) { this.coreCs = coreCs; }
    public int getResumeScore() { return resumeScore; }
    public void setResumeScore(int resumeScore) { this.resumeScore = resumeScore; }
    public int getInterview() { return interview; }
    public void setInterview(int interview) { this.interview = interview; }
    public int getCommunication() { return communication; }
    public void setCommunication(int communication) { this.communication = communication; }
    public int getCodingScore() { return codingScore; }
    public void setCodingScore(int codingScore) { this.codingScore = codingScore; }
    public int getSkillsScore() { return skillsScore; }
    public void setSkillsScore(int skillsScore) { this.skillsScore = skillsScore; }
    public int getRoadmapScore() { return roadmapScore; }
    public void setRoadmapScore(int roadmapScore) { this.roadmapScore = roadmapScore; }
    public int getProjectsScore() { return projectsScore; }
    public void setProjectsScore(int projectsScore) { this.projectsScore = projectsScore; }
    public int getConsistencyScore() { return consistencyScore; }
    public void setConsistencyScore(int consistencyScore) { this.consistencyScore = consistencyScore; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
