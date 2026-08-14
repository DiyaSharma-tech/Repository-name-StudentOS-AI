package com.studentos.notification;

import com.studentos.auth.User;
import jakarta.persistence.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "notification_preferences",
        uniqueConstraints = @UniqueConstraint(name = "uk_notif_pref_user", columnNames = {"user_id"}))
public class NotificationPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "opportunity_enabled", nullable = false)
    private boolean opportunityEnabled = true;

    @Column(name = "application_enabled", nullable = false)
    private boolean applicationEnabled = true;

    @Column(name = "news_enabled", nullable = false)
    private boolean newsEnabled = true;

    @Column(name = "community_enabled", nullable = false)
    private boolean communityEnabled = true;

    @Column(name = "recommendation_enabled", nullable = false)
    private boolean recommendationEnabled = true;

    @Column(name = "ai_enabled", nullable = false)
    private boolean aiEnabled = true;

    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled = true;

    @Column(name = "push_enabled", nullable = false)
    private boolean pushEnabled = false;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public boolean isOpportunityEnabled() { return opportunityEnabled; }
    public void setOpportunityEnabled(boolean opportunityEnabled) { this.opportunityEnabled = opportunityEnabled; }
    public boolean isApplicationEnabled() { return applicationEnabled; }
    public void setApplicationEnabled(boolean applicationEnabled) { this.applicationEnabled = applicationEnabled; }
    public boolean isNewsEnabled() { return newsEnabled; }
    public void setNewsEnabled(boolean newsEnabled) { this.newsEnabled = newsEnabled; }
    public boolean isCommunityEnabled() { return communityEnabled; }
    public void setCommunityEnabled(boolean communityEnabled) { this.communityEnabled = communityEnabled; }
    public boolean isRecommendationEnabled() { return recommendationEnabled; }
    public void setRecommendationEnabled(boolean recommendationEnabled) { this.recommendationEnabled = recommendationEnabled; }
    public boolean isAiEnabled() { return aiEnabled; }
    public void setAiEnabled(boolean aiEnabled) { this.aiEnabled = aiEnabled; }
    public boolean isEmailEnabled() { return emailEnabled; }
    public void setEmailEnabled(boolean emailEnabled) { this.emailEnabled = emailEnabled; }
    public boolean isPushEnabled() { return pushEnabled; }
    public void setPushEnabled(boolean pushEnabled) { this.pushEnabled = pushEnabled; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public boolean isTypeEnabled(NotificationType type) {
        if (type == null || type.isSecurityOrSystem()) return true;
        return switch (type) {
            case OPPORTUNITY -> opportunityEnabled;
            case APPLICATION -> applicationEnabled;
            case NEWS -> newsEnabled;
            case COMMUNITY, MODERATION -> communityEnabled;
            case RECOMMENDATION -> recommendationEnabled;
            case AI -> aiEnabled;
            case RESUME -> aiEnabled;
            case ACHIEVEMENT, ROADMAP, LEARNING, CODING, INTERVIEW, PROFILE, CAREER -> recommendationEnabled;
            default -> true;
        };
    }
}
