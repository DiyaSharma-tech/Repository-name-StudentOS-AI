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

import java.time.LocalDateTime;

/**
 * Lightweight activity log (VIEWED / SAVED / APPLIED / REJECTED / OFFERED).
 * Records are created at most once per (user, opportunity, activity) so the
 * log stays small (US-OPP-17).
 */
@Entity
@Table(name = "opportunity_activity",
        indexes = {
                @Index(name = "idx_opportunity_activity_user", columnList = "user_id"),
                @Index(name = "idx_opportunity_activity_opportunity", columnList = "opportunity_id")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_opportunity_activity_user_opportunity_type",
                        columnNames = {"user_id", "opportunity_id", "activity_type"})
        })
public class OpportunityActivity {

    public enum ActivityType { VIEWED, SAVED, APPLIED, REJECTED, OFFERED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "opportunity_id", nullable = false)
    private Long opportunityId;

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type", nullable = false)
    private ActivityType activityType;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public OpportunityActivity() {
    }

    public OpportunityActivity(Long userId, Long opportunityId, ActivityType activityType) {
        this.userId = userId;
        this.opportunityId = opportunityId;
        this.activityType = activityType;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getOpportunityId() { return opportunityId; }
    public ActivityType getActivityType() { return activityType; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
