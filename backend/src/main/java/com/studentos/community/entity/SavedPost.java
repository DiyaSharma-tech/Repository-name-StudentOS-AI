package com.studentos.community.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "saved_posts",
        indexes = {@Index(name = "idx_saved_posts_user", columnList = "user_id"), @Index(name = "idx_saved_posts_post", columnList = "post_id")},
        uniqueConstraints = @UniqueConstraint(name = "uk_saved_posts_user_post", columnNames = {"user_id", "post_id"}))
public class SavedPost {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "post_id", nullable = false) private Long postId;
    @CreationTimestamp @Column(name = "saved_at", updatable = false) private LocalDateTime savedAt;
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getPostId() { return postId; }
    public void setPostId(Long postId) { this.postId = postId; }
}
