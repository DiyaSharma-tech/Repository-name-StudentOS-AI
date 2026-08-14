package com.studentos.community.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "connections",
        indexes = {
                @Index(name = "idx_connections_requester", columnList = "requester_id"),
                @Index(name = "idx_connections_receiver", columnList = "receiver_id"),
                @Index(name = "idx_connections_status", columnList = "status")
        },
        uniqueConstraints = @UniqueConstraint(name = "uk_connections_pair",
                columnNames = {"requester_id", "receiver_id"}))
public class Connection {
    public enum Status { PENDING, ACCEPTED, REJECTED, BLOCKED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "requester_id", nullable = false) private Long requesterId;
    @Column(name = "receiver_id", nullable = false) private Long receiverId;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Status status = Status.PENDING;
    @Column(length = 500) private String message;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private LocalDateTime createdAt;
    @UpdateTimestamp @Column(name = "updated_at") private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public Long getRequesterId() { return requesterId; }
    public void setRequesterId(Long requesterId) { this.requesterId = requesterId; }
    public Long getReceiverId() { return receiverId; }
    public void setReceiverId(Long receiverId) { this.receiverId = receiverId; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
