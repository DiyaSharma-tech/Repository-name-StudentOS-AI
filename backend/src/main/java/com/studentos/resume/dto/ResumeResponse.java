package com.studentos.resume.dto;

import com.studentos.resume.Resume;
import com.studentos.resume.ResumeAchievement;
import com.studentos.resume.ResumeCertification;
import com.studentos.resume.ResumeEducation;
import com.studentos.resume.ResumeExperience;
import com.studentos.resume.ResumeProject;
import com.studentos.resume.ResumeSkill;

import java.time.LocalDate;
import java.util.List;

public record ResumeResponse(
        Long id,
        String title,
        String fullName,
        String email,
        String phone,
        String location,
        String summary,
        String careerObjective,
        String githubUrl,
        String linkedinUrl,
        String portfolioUrl,
        String fileName,
        String status,
        Integer score,
        Integer atsScore,
        String analyzedAt,
        String createdAt,
        String updatedAt,
        int versionCount,
        ResumeAnalysisDTO analysis,
        List<EducationDTO> education,
        List<ExperienceDTO> experience,
        List<ProjectDTO> projects,
        List<SkillDTO> skills,
        List<CertificationDTO> certifications,
        List<AchievementDTO> achievements) {

    public record EducationDTO(Long id, String institution, String degree, String fieldOfStudy,
                               LocalDate startDate, LocalDate endDate, String grade, String description) {}
    public record ExperienceDTO(Long id, String company, String role, String location,
                                LocalDate startDate, LocalDate endDate, boolean currentlyWorking, String description) {}
    public record ProjectDTO(Long id, String name, String description, List<String> technologies,
                             String githubUrl, String liveUrl, LocalDate startDate, LocalDate endDate) {}
    public record SkillDTO(Long id, String skillName, String category, int proficiency) {}
    public record CertificationDTO(Long id, String name, String issuer, LocalDate issueDate,
                                   String credentialUrl, String description) {}
    public record AchievementDTO(Long id, String title, String description, LocalDate date) {}

    public static ResumeResponse from(Resume resume, int versionCount, ResumeAnalysisDTO analysis,
                                      List<ResumeEducation> education, List<ResumeExperience> experience,
                                      List<ResumeProject> projects, List<ResumeSkill> skills,
                                      List<ResumeCertification> certifications, List<ResumeAchievement> achievements) {
        return new ResumeResponse(
                resume.getId(), resume.getTitle(), resume.getFullName(), resume.getEmail(), resume.getPhone(),
                resume.getLocation(), resume.getSummary(), resume.getCareerObjective(), resume.getGithubUrl(),
                resume.getLinkedinUrl(), resume.getPortfolioUrl(), resume.getFileName(),
                resume.getStatus().name(), resume.getScore(), resume.getAtsScore(),
                resume.getAnalyzedAt() == null ? null : resume.getAnalyzedAt().toString(),
                resume.getCreatedAt() == null ? null : resume.getCreatedAt().toString(),
                resume.getUpdatedAt() == null ? null : resume.getUpdatedAt().toString(),
                versionCount, analysis,
                education.stream().map(e -> new EducationDTO(e.getId(), e.getInstitution(), e.getDegree(),
                        e.getFieldOfStudy(), e.getStartDate(), e.getEndDate(), e.getGrade(), e.getDescription())).toList(),
                experience.stream().map(e -> new ExperienceDTO(e.getId(), e.getCompany(), e.getRole(),
                        e.getLocation(), e.getStartDate(), e.getEndDate(), e.isCurrentlyWorking(), e.getDescription())).toList(),
                projects.stream().map(p -> new ProjectDTO(p.getId(), p.getName(), p.getDescription(),
                        p.getTechnologies(), p.getGithubUrl(), p.getLiveUrl(), p.getStartDate(), p.getEndDate())).toList(),
                skills.stream().map(s -> new SkillDTO(s.getId(), s.getSkillName(),
                        s.getCategory() == null ? null : s.getCategory().name(), s.getProficiency())).toList(),
                certifications.stream().map(c -> new CertificationDTO(c.getId(), c.getName(), c.getIssuer(),
                        c.getIssueDate(), c.getCredentialUrl(), c.getDescription())).toList(),
                achievements.stream().map(a -> new AchievementDTO(a.getId(), a.getTitle(), a.getDescription(),
                        a.getDate())).toList());
    }
}
