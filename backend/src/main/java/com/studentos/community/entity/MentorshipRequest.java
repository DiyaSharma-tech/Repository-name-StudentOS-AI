package com.studentos.community.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "mentorship_requests",
        indexes = {@Index(name = "idx_mentorship_requests_mentor", columnList = "mentor_id"), @Index(name = "idx_mentorship_requests_mentee", columnList = "mentee_id")},
        uniqueConstraints = @UniqueConstraint(name = "uk_mentorship_requests_pair_status", columnNames = {"mentor_id", "mentee_id", "status"}))
public class MentorshipRequest {
    public enum Status { PENDING, ACCEPTED, REJECTED, CANCELLED, COMPLETED }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "mentor_id", nullable = false) private Long mentorId;
    @Column(name = "mentee_id", nullable = false) private Long menteeId;
    @Column(length = 1000) private String message;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Status status = Status.PENDING;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private LocalDateTime createdAt;
    @UpdateTimestamp @Column(name = "updated_at") private LocalDateTime updatedAt;
    public Long getId() { return id; }
    public Long getMentorId() { return mentorId; }
    public void setMentorId(Long mentorId) { this.mentorId = mentorId; }
    public Long getMenteeId() { return menteeId; }
    public void setMenteeId(Long menteeId) { this.menteeId = menteeId; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
