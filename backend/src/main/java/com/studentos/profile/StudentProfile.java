package com.studentos.profile;

import com.studentos.auth.User;
import com.studentos.common.JsonListConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "student_profiles")
public class StudentProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "college")
    private String college;

    @Column(name = "department")
    private String department;

    @Column(name = "branch")
    private String branch;

    @Column(name = "semester")
    private Integer semester;

    @Column(name = "section")
    private String section;

    @Column(name = "cgpa", precision = 4, scale = 2)
    private java.math.BigDecimal cgpa;

    @Column(name = "backlogs")
    private Integer backlogs;

    @Column(name = "graduation_year")
    private Integer graduationYear;

    @Column(name = "years_of_experience", precision = 4, scale = 1)
    private java.math.BigDecimal yearsOfExperience;

    @Convert(converter = JsonListConverter.class)
    @Column(name = "skills", columnDefinition = "json")
    private List<String> skills = new ArrayList<>();

    @Convert(converter = JsonListConverter.class)
    @Column(name = "interests", columnDefinition = "json")
    private List<String> interests = new ArrayList<>();

    @Convert(converter = JsonListConverter.class)
    @Column(name = "favorite_subjects", columnDefinition = "json")
    private List<String> favoriteSubjects = new ArrayList<>();

    @Convert(converter = JsonListConverter.class)
    @Column(name = "weak_subjects", columnDefinition = "json")
    private List<String> weakSubjects = new ArrayList<>();

    @Column(name = "career_goal")
    private String careerGoal;

    @Column(name = "dream_company")
    private String dreamCompany;

    @Column(name = "github_url")
    private String githubUrl;

    @Column(name = "linkedin_url")
    private String linkedinUrl;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getCollege() { return college; }
    public void setCollege(String college) { this.college = college; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getBranch() { return branch; }
    public void setBranch(String branch) { this.branch = branch; }
    public Integer getSemester() { return semester; }
    public void setSemester(Integer semester) { this.semester = semester; }
    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }
    public java.math.BigDecimal getCgpa() { return cgpa; }
    public void setCgpa(java.math.BigDecimal cgpa) { this.cgpa = cgpa; }
    public Integer getBacklogs() { return backlogs; }
    public void setBacklogs(Integer backlogs) { this.backlogs = backlogs; }
    public Integer getGraduationYear() { return graduationYear; }
    public void setGraduationYear(Integer graduationYear) { this.graduationYear = graduationYear; }
    public java.math.BigDecimal getYearsOfExperience() { return yearsOfExperience; }
    public void setYearsOfExperience(java.math.BigDecimal yearsOfExperience) { this.yearsOfExperience = yearsOfExperience; }
    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }
    public List<String> getInterests() { return interests; }
    public void setInterests(List<String> interests) { this.interests = interests; }
    public List<String> getFavoriteSubjects() { return favoriteSubjects; }
    public void setFavoriteSubjects(List<String> favoriteSubjects) { this.favoriteSubjects = favoriteSubjects; }
    public List<String> getWeakSubjects() { return weakSubjects; }
    public void setWeakSubjects(List<String> weakSubjects) { this.weakSubjects = weakSubjects; }
    public String getCareerGoal() { return careerGoal; }
    public void setCareerGoal(String careerGoal) { this.careerGoal = careerGoal; }
    public String getDreamCompany() { return dreamCompany; }
    public void setDreamCompany(String dreamCompany) { this.dreamCompany = dreamCompany; }
    public String getGithubUrl() { return githubUrl; }
    public void setGithubUrl(String githubUrl) { this.githubUrl = githubUrl; }
    public String getLinkedinUrl() { return linkedinUrl; }
    public void setLinkedinUrl(String linkedinUrl) { this.linkedinUrl = linkedinUrl; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}