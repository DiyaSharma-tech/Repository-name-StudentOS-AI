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
        name = "saved_news",
        uniqueConstraints = @UniqueConstraint(name = "uk_user_saved_news", columnNames = {"user_id", "news_article_id"})
)
public class SavedNews {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "news_article_id", nullable = false)
    private Long newsArticleId;

    @CreationTimestamp
    @Column(name = "saved_at", updatable = false)
    private LocalDateTime savedAt;

    public SavedNews() {}

    public SavedNews(Long userId, Long newsArticleId) {
        this.userId = userId;
        this.newsArticleId = newsArticleId;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getNewsArticleId() { return newsArticleId; }
    public void setNewsArticleId(Long newsArticleId) { this.newsArticleId = newsArticleId; }
    public LocalDateTime getSavedAt() { return savedAt; }
}
