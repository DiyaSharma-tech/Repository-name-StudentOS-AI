package com.studentos.community.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "community_members",
        indexes = {@Index(name = "idx_community_members_community", columnList = "community_id"), @Index(name = "idx_community_members_user", columnList = "user_id")},
        uniqueConstraints = @UniqueConstraint(name = "uk_community_members_community_user", columnNames = {"community_id", "user_id"}))
public class CommunityMember {
    public enum Role { MEMBER, MODERATOR, OWNER }
    public enum Status { ACTIVE, BANNED, LEFT, PENDING_APPROVAL }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "community_id", nullable = false) private Long communityId;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Role role = Role.MEMBER;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Status status = Status.ACTIVE;
    @CreationTimestamp @Column(name = "joined_at", updatable = false) private LocalDateTime joinedAt;

    public Long getId() { return id; }
    public Long getCommunityId() { return communityId; }
    public void setCommunityId(Long communityId) { this.communityId = communityId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public LocalDateTime getJoinedAt() { return joinedAt; }
}
