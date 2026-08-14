package com.studentos.community.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "community_posts",
        indexes = {
                @Index(name = "idx_community_posts_user", columnList = "user_id"),
                @Index(name = "idx_community_posts_created", columnList = "created_at"),
                @Index(name = "idx_community_posts_type", columnList = "post_type"),
                @Index(name = "idx_community_posts_community", columnList = "community_id")
        })
public class CommunityPost {
    public enum PostType { GENERAL, CAREER, PROJECT, PLACEMENT, INTERNSHIP, QUESTION, ACHIEVEMENT, DISCUSSION, RESOURCE, ANNOUNCEMENT }
    public enum Visibility { PUBLIC, CONNECTIONS, COMMUNITY, PRIVATE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(length = 255) private String title;
    @Column(columnDefinition = "text", nullable = false) private String content;
    @Enumerated(EnumType.STRING) @Column(name = "post_type", nullable = false) private PostType postType = PostType.GENERAL;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Visibility visibility = Visibility.PUBLIC;
    @Column(name = "community_id") private Long communityId;
    @Column(name = "shared_post_id") private Long sharedPostId;
    @Column(name = "is_pinned", nullable = false) private boolean isPinned = false;
    @Column(name = "view_count", nullable = false) private int viewCount = 0;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private LocalDateTime createdAt;
    @UpdateTimestamp @Column(name = "updated_at") private LocalDateTime updatedAt;
    @Column(name = "edited_at") private LocalDateTime editedAt;
    @Column(name = "deleted_at") private LocalDateTime deletedAt;

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public PostType getPostType() { return postType; }
    public void setPostType(PostType postType) { this.postType = postType; }
    public Visibility getVisibility() { return visibility; }
    public void setVisibility(Visibility visibility) { this.visibility = visibility; }
    public Long getCommunityId() { return communityId; }
    public void setCommunityId(Long communityId) { this.communityId = communityId; }
    public Long getSharedPostId() { return sharedPostId; }
    public void setSharedPostId(Long sharedPostId) { this.sharedPostId = sharedPostId; }
    public boolean isPinned() { return isPinned; }
    public void setPinned(boolean pinned) { isPinned = pinned; }
    public int getViewCount() { return viewCount; }
    public void setViewCount(int viewCount) { this.viewCount = viewCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getEditedAt() { return editedAt; }
    public void setEditedAt(LocalDateTime editedAt) { this.editedAt = editedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
}
