package com.studentos.community.entity;

import com.studentos.common.JsonListConverter;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "mentorship_profiles",
        indexes = @Index(name = "idx_mentorship_profiles_user", columnList = "user_id"),
        uniqueConstraints = @UniqueConstraint(name = "uk_mentorship_profiles_user", columnNames = "user_id"))
public class MentorshipProfile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    private String headline;
    @Column(columnDefinition = "text") private String bio;
    @Convert(converter = JsonListConverter.class) @Column(columnDefinition = "json") private List<String> skills = new ArrayList<>();
    @Convert(converter = JsonListConverter.class) @Column(columnDefinition = "json") private List<String> topics = new ArrayList<>();
    private String availability;
    @Column(name = "max_mentees", nullable = false) private int maxMentees = 3;
    @Column(nullable = false) private boolean active = true;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private LocalDateTime createdAt;
    @UpdateTimestamp @Column(name = "updated_at") private LocalDateTime updatedAt;
    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getHeadline() { return headline; }
    public void setHeadline(String headline) { this.headline = headline; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }
    public List<String> getTopics() { return topics; }
    public void setTopics(List<String> topics) { this.topics = topics; }
    public String getAvailability() { return availability; }
    public void setAvailability(String availability) { this.availability = availability; }
    public int getMaxMentees() { return maxMentees; }
    public void setMaxMentees(int maxMentees) { this.maxMentees = maxMentees; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
