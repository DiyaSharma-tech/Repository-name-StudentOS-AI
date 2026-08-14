package com.studentos.community.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "blocked_users",
        indexes = {@Index(name = "idx_blocked_users_blocker", columnList = "blocker_id"), @Index(name = "idx_blocked_users_blocked", columnList = "blocked_id")},
        uniqueConstraints = @UniqueConstraint(name = "uk_blocked_users_pair", columnNames = {"blocker_id", "blocked_id"}))
public class BlockedUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "blocker_id", nullable = false) private Long blockerId;
    @Column(name = "blocked_id", nullable = false) private Long blockedId;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private LocalDateTime createdAt;
    public Long getBlockerId() { return blockerId; }
    public void setBlockerId(Long blockerId) { this.blockerId = blockerId; }
    public Long getBlockedId() { return blockedId; }
    public void setBlockedId(Long blockedId) { this.blockedId = blockedId; }
}
