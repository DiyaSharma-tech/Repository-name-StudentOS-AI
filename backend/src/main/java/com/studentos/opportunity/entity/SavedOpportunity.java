package com.studentos.opportunity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * A student's saved (watchlisted) opportunity (US-OPP-11).
 * UNIQUE(user_id, opportunity_id) is enforced at the database level.
 */
@Entity
@Table(name = "saved_opportunities",
        indexes = {
                @Index(name = "idx_saved_opportunities_user", columnList = "user_id"),
                @Index(name = "idx_saved_opportunities_opportunity", columnList = "opportunity_id")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_saved_opportunities_user_opportunity",
                        columnNames = {"user_id", "opportunity_id"})
        })
public class SavedOpportunity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "opportunity_id", nullable = false)
    private Long opportunityId;

    @CreationTimestamp
    @Column(name = "saved_at", updatable = false)
    private LocalDateTime savedAt;

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getOpportunityId() { return opportunityId; }
    public void setOpportunityId(Long opportunityId) { this.opportunityId = opportunityId; }
    public LocalDateTime getSavedAt() { return savedAt; }
}
