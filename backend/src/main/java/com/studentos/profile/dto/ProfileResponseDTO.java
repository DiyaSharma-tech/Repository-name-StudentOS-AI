package com.studentos.profile.dto;

import com.studentos.profile.StudentProfile;

import java.math.BigDecimal;
import java.util.List;

public record ProfileResponseDTO(
        Long id,
        String name,
        String email,
        String phone,
        String college,
        String department,
        String branch,
        Integer semester,
        String section,
        BigDecimal cgpa,
        Integer backlogs,
        Integer graduationYear,
        BigDecimal yearsOfExperience,
        List<String> skills,
        List<String> interests,
        List<String> favoriteSubjects,
        List<String> weakSubjects,
        String careerGoal,
        String dreamCompany,
        String githubUrl,
        String linkedinUrl
) {
    public static ProfileResponseDTO from(StudentProfile profile) {
        return new ProfileResponseDTO(
                profile.getId(),
                profile.getUser().getName(),
                profile.getUser().getEmail(),
                profile.getUser().getPhone(),
                profile.getCollege(),
                profile.getDepartment(),
                profile.getBranch(),
                profile.getSemester(),
                profile.getSection(),
                profile.getCgpa(),
                profile.getBacklogs(),
                profile.getGraduationYear(),
                profile.getYearsOfExperience(),
                profile.getSkills(),
                profile.getInterests(),
                profile.getFavoriteSubjects(),
                profile.getWeakSubjects(),
                profile.getCareerGoal(),
                profile.getDreamCompany(),
                profile.getGithubUrl(),
                profile.getLinkedinUrl()
        );
    }
}
