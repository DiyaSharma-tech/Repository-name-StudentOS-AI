package com.studentos.portfolio;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "project_team_members",
        uniqueConstraints = @UniqueConstraint(name = "uk_project_team_user", columnNames = {"project_id", "member_user_id"}))
public class ProjectTeamMember {
    public enum Role { OWNER, ADMIN, DEVELOPER, DESIGNER, AI_ENGINEER, TESTER, DOCUMENTATION }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "project_id", nullable = false)
    private Long projectId;
    @Column(name = "member_user_id", nullable = false)
    private Long memberUserId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private Role role = Role.DEVELOPER;
    @CreationTimestamp @Column(name = "joined_at", updatable = false)
    private LocalDateTime joinedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getMemberUserId() { return memberUserId; }
    public void setMemberUserId(Long memberUserId) { this.memberUserId = memberUserId; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public LocalDateTime getJoinedAt() { return joinedAt; }
}
