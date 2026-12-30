package com.studentos.opportunity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Status-change history for an opportunity application (US-OPP-17).
 */
@Entity
@Table(name = "opportunity_application_history",
        indexes = {
                @Index(name = "idx_app_history_application_changed_at", columnList = "application_id, changed_at")
        })
public class OpportunityApplicationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Column(name = "from_status", length = 30)
    private String fromStatus;

    @Column(name = "to_status", length = 30, nullable = false)
    private String toStatus;

    @Column(columnDefinition = "text")
    private String notes;

    @CreationTimestamp
    @Column(name = "changed_at", updatable = false)
    private LocalDateTime changedAt;

    public OpportunityApplicationHistory() {
    }

    public OpportunityApplicationHistory(Long applicationId, String fromStatus, String toStatus, String notes) {
        this.applicationId = applicationId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.notes = notes;
    }

    public Long getId() { return id; }
    public Long getApplicationId() { return applicationId; }
    public String getFromStatus() { return fromStatus; }
    public String getToStatus() { return toStatus; }
    public String getNotes() { return notes; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
