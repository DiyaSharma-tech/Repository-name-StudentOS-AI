package com.studentos.news.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "news_read_history",
        uniqueConstraints = @UniqueConstraint(name = "uk_user_read_news", columnNames = {"user_id", "news_article_id"})
)
public class NewsReadHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "news_article_id", nullable = false)
    private Long newsArticleId;

    @CreationTimestamp
    @Column(name = "read_at", updatable = false)
    private LocalDateTime readAt;

    public NewsReadHistory() {}

    public NewsReadHistory(Long userId, Long newsArticleId) {
        this.userId = userId;
        this.newsArticleId = newsArticleId;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getNewsArticleId() { return newsArticleId; }
    public void setNewsArticleId(Long newsArticleId) { this.newsArticleId = newsArticleId; }
    public LocalDateTime getReadAt() { return readAt; }
}
