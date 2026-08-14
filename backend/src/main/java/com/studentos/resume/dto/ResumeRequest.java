package com.studentos.resume.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ResumeRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 150, message = "Title must be at most 150 characters")
    private String title;

    @Size(max = 150, message = "Full name must be at most 150 characters")
    private String fullName;

    @Email(message = "Email must be valid")
    @Size(max = 150, message = "Email must be at most 150 characters")
    private String email;

    @Size(max = 30, message = "Phone must be at most 30 characters")
    private String phone;

    @Size(max = 150, message = "Location must be at most 150 characters")
    private String location;

    @Size(max = 2000, message = "Summary must be at most 2000 characters")
    private String summary;

    @Size(max = 2000, message = "Career objective must be at most 2000 characters")
    private String careerObjective;

    @Pattern(regexp = "^(https?://.*)?$", message = "GitHub URL must be a valid http(s) URL")
    @Size(max = 300)
    private String githubUrl;

    @Pattern(regexp = "^(https?://.*)?$", message = "LinkedIn URL must be a valid http(s) URL")
    @Size(max = 300)
    private String linkedinUrl;

    @Pattern(regexp = "^(https?://.*)?$", message = "Portfolio URL must be a valid http(s) URL")
    @Size(max = 300)
    private String portfolioUrl;

    @Valid
    private List<EducationRequest> education = new ArrayList<>();

    @Valid
    private List<ExperienceRequest> experience = new ArrayList<>();

    @Valid
    private List<ProjectRequest> projects = new ArrayList<>();

    @Valid
    private List<SkillRequest> skills = new ArrayList<>();

    @Valid
    private List<CertificationRequest> certifications = new ArrayList<>();

    @Valid
    private List<AchievementRequest> achievements = new ArrayList<>();

    public static class EducationRequest {
        @NotBlank(message = "Institution is required")
        @Size(max = 200)
        private String institution;
        @Size(max = 150)
        private String degree;
        @Size(max = 150)
        private String fieldOfStudy;
        private LocalDate startDate;
        private LocalDate endDate;
        @Size(max = 50)
        private String grade;
        @Size(max = 5000)
        private String description;
        private int displayOrder;

        public String getInstitution() { return institution; }
        public void setInstitution(String institution) { this.institution = institution; }
        public String getDegree() { return degree; }
        public void setDegree(String degree) { this.degree = degree; }
        public String getFieldOfStudy() { return fieldOfStudy; }
        public void setFieldOfStudy(String fieldOfStudy) { this.fieldOfStudy = fieldOfStudy; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
        public String getGrade() { return grade; }
        public void setGrade(String grade) { this.grade = grade; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public int getDisplayOrder() { return displayOrder; }
        public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
    }

    public static class ExperienceRequest {
        @NotBlank(message = "Company is required")
        @Size(max = 200)
        private String company;
        @NotBlank(message = "Role is required")
        @Size(max = 150)
        private String role;
        @Size(max = 150)
        private String location;
        private LocalDate startDate;
        private LocalDate endDate;
        private boolean currentlyWorking;
        @Size(max = 5000)
        private String description;
        private int displayOrder;

        public String getCompany() { return company; }
        public void setCompany(String company) { this.company = company; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
        public boolean isCurrentlyWorking() { return currentlyWorking; }
        public void setCurrentlyWorking(boolean currentlyWorking) { this.currentlyWorking = currentlyWorking; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public int getDisplayOrder() { return displayOrder; }
        public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
    }

    public static class ProjectRequest {
        @NotBlank(message = "Project name is required")
        @Size(max = 200)
        private String name;
        @Size(max = 5000)
        private String description;
        private List<String> technologies = new ArrayList<>();
        @Pattern(regexp = "^(https?://.*)?$", message = "Project GitHub URL must be a valid http(s) URL")
        @Size(max = 300)
        private String githubUrl;
        @Pattern(regexp = "^(https?://.*)?$", message = "Live URL must be a valid http(s) URL")
        @Size(max = 300)
        private String liveUrl;
        private LocalDate startDate;
        private LocalDate endDate;
        private int displayOrder;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public List<String> getTechnologies() { return technologies; }
        public void setTechnologies(List<String> technologies) { this.technologies = technologies; }
        public String getGithubUrl() { return githubUrl; }
        public void setGithubUrl(String githubUrl) { this.githubUrl = githubUrl; }
        public String getLiveUrl() { return liveUrl; }
        public void setLiveUrl(String liveUrl) { this.liveUrl = liveUrl; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
        public int getDisplayOrder() { return displayOrder; }
        public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
    }

    public static class SkillRequest {
        @NotBlank(message = "Skill name is required")
        @Size(max = 100)
        private String skillName;
        private String category;
        private Integer proficiency;
        private int displayOrder;

        public String getSkillName() { return skillName; }
        public void setSkillName(String skillName) { this.skillName = skillName; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public Integer getProficiency() { return proficiency; }
        public void setProficiency(Integer proficiency) { this.proficiency = proficiency; }
        public int getDisplayOrder() { return displayOrder; }
        public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
    }

    public static class CertificationRequest {
        @NotBlank(message = "Certification name is required")
        @Size(max = 200)
        private String name;
        @Size(max = 200)
        private String issuer;
        private LocalDate issueDate;
        @Pattern(regexp = "^(https?://.*)?$", message = "Credential URL must be a valid http(s) URL")
        @Size(max = 300)
        private String credentialUrl;
        @Size(max = 5000)
        private String description;
        private int displayOrder;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getIssuer() { return issuer; }
        public void setIssuer(String issuer) { this.issuer = issuer; }
        public LocalDate getIssueDate() { return issueDate; }
        public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }
        public String getCredentialUrl() { return credentialUrl; }
        public void setCredentialUrl(String credentialUrl) { this.credentialUrl = credentialUrl; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public int getDisplayOrder() { return displayOrder; }
        public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
    }

    public static class AchievementRequest {
        @NotBlank(message = "Achievement title is required")
        @Size(max = 200)
        private String title;
        @Size(max = 5000)
        private String description;
        private LocalDate date;
        private int displayOrder;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public LocalDate getDate() { return date; }
        public void setDate(LocalDate date) { this.date = date; }
        public int getDisplayOrder() { return displayOrder; }
        public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getCareerObjective() { return careerObjective; }
    public void setCareerObjective(String careerObjective) { this.careerObjective = careerObjective; }
    public String getGithubUrl() { return githubUrl; }
    public void setGithubUrl(String githubUrl) { this.githubUrl = githubUrl; }
    public String getLinkedinUrl() { return linkedinUrl; }
    public void setLinkedinUrl(String linkedinUrl) { this.linkedinUrl = linkedinUrl; }
    public String getPortfolioUrl() { return portfolioUrl; }
    public void setPortfolioUrl(String portfolioUrl) { this.portfolioUrl = portfolioUrl; }
    public List<EducationRequest> getEducation() { return education; }
    public void setEducation(List<EducationRequest> education) { this.education = education; }
    public List<ExperienceRequest> getExperience() { return experience; }
    public void setExperience(List<ExperienceRequest> experience) { this.experience = experience; }
    public List<ProjectRequest> getProjects() { return projects; }
    public void setProjects(List<ProjectRequest> projects) { this.projects = projects; }
    public List<SkillRequest> getSkills() { return skills; }
    public void setSkills(List<SkillRequest> skills) { this.skills = skills; }
    public List<CertificationRequest> getCertifications() { return certifications; }
    public void setCertifications(List<CertificationRequest> certifications) { this.certifications = certifications; }
    public List<AchievementRequest> getAchievements() { return achievements; }
    public void setAchievements(List<AchievementRequest> achievements) { this.achievements = achievements; }
}
