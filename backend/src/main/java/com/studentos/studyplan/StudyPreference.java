package com.studentos.studyplan;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "study_preferences",
        uniqueConstraints = @UniqueConstraint(name = "uk_study_pref_user", columnNames = {"user_id"}))
public class StudyPreference {

    public enum Focus { LEARNING, CODING, CAREER, PLACEMENT, BALANCED }
    public enum Difficulty { LIGHT, MODERATE, INTENSIVE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "daily_minutes", nullable = false)
    private int dailyMinutes = 120;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_focus", nullable = false, length = 20)
    private Focus preferredFocus = Focus.BALANCED;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_difficulty", nullable = false, length = 20)
    private Difficulty preferredDifficulty = Difficulty.MODERATE;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public int getDailyMinutes() { return dailyMinutes; }
    public void setDailyMinutes(int dailyMinutes) { this.dailyMinutes = dailyMinutes; }
    public Focus getPreferredFocus() { return preferredFocus; }
    public void setPreferredFocus(Focus preferredFocus) { this.preferredFocus = preferredFocus; }
    public Difficulty getPreferredDifficulty() { return preferredDifficulty; }
    public void setPreferredDifficulty(Difficulty preferredDifficulty) { this.preferredDifficulty = preferredDifficulty; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
