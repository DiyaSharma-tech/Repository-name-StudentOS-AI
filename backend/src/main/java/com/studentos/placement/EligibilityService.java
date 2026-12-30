package com.studentos.placement;

import com.studentos.placement.dto.EligibilityDTO;
import com.studentos.placement.entity.CompanyRequirement;
import com.studentos.placement.entity.PlacementDrive;
import com.studentos.placement.repository.CompanyRequirementRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.ResumeRepository;
import com.studentos.resume.ResumeSkill;
import com.studentos.resume.ResumeSkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Deterministic eligibility engine (US-PLACE-05, sections 20-23, 83-84).
 *
 *   StudentProfile + drive/company requirements -> ELIGIBLE | NOT_ELIGIBLE | UNKNOWN
 *
 * Rules:
 *   - A requirement with no value configured is skipped (not checked).
 *   - If the student profile does not carry the data a requirement needs,
 *     that check is UNVERIFIED and the overall result becomes UNKNOWN.
 *     Missing data is NEVER treated as eligible.
 *   - AI is never involved in this decision (section 40).
 *
 * Drive-level requirements override company-level ones when both exist.
 */
@Service
public class EligibilityService {

    private final CompanyRequirementRepository requirementRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeSkillRepository resumeSkillRepository;
    private final com.studentos.profile.ProfileRepository profileRepository;

    public EligibilityService(CompanyRequirementRepository requirementRepository,
                              ResumeRepository resumeRepository,
                              ResumeSkillRepository resumeSkillRepository,
                              com.studentos.profile.ProfileRepository profileRepository) {
        this.requirementRepository = requirementRepository;
        this.resumeRepository = resumeRepository;
        this.resumeSkillRepository = resumeSkillRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional(readOnly = true)
    public EligibilityDTO checkDrive(Long userId, PlacementDrive drive) {
        return checkDrive(userId, drive, profileOf(userId), null);
    }

    @Transactional(readOnly = true)
    public EligibilityDTO checkDrive(Long userId, PlacementDrive drive,
                                     StudentProfile profile, Set<String> preloadedSkills) {
        CompanyRequirement company = requirementRepository.findByCompanyId(drive.getCompanyId()).orElse(null);
        Set<String> skills = preloadedSkills == null ? skillSet(userId, profile) : preloadedSkills;
        return check(profile, drive, company, skills);
    }

    @Transactional(readOnly = true)
    public EligibilityDTO checkCompany(Long userId, Long companyId) {
        CompanyRequirement company = requirementRepository.findByCompanyId(companyId).orElse(null);
        return check(userId, null, company);
    }

    private EligibilityDTO check(Long userId, PlacementDrive drive, CompanyRequirement company) {
        StudentProfile profile = profileOf(userId);
        return check(profile, drive, company, skillSet(userId, profile));
    }

    private EligibilityDTO check(StudentProfile profile, PlacementDrive drive,
                                 CompanyRequirement company, Set<String> studentSkills) {

        List<EligibilityDTO.RequirementCheck> checks = new ArrayList<>();

        // CGPA (drive overrides company)
        BigDecimal minCgpa = pick(drive == null ? null : drive.getMinimumCgpa(),
                company == null ? null : company.getMinimumCgpa());
        if (minCgpa != null) {
            if (profile == null || profile.getCgpa() == null) {
                checks.add(fail("Minimum CGPA", fmt(minCgpa), null, false));
            } else {
                checks.add(passFail("Minimum CGPA", fmt(minCgpa), fmt(profile.getCgpa()),
                        profile.getCgpa().compareTo(minCgpa) >= 0));
            }
        }

        // Backlogs
        Integer maxBacklogs = pick(drive == null ? null : drive.getMaximumBacklogs(),
                company == null ? null : company.getMaximumBacklogs());
        if (maxBacklogs != null) {
            if (profile == null || profile.getBacklogs() == null) {
                checks.add(fail("Maximum Backlogs", String.valueOf(maxBacklogs), null, false));
            } else {
                checks.add(passFail("Maximum Backlogs", String.valueOf(maxBacklogs),
                        String.valueOf(profile.getBacklogs()), profile.getBacklogs() <= maxBacklogs));
            }
        }

        // Degree. The profile stores the student's department/branch (e.g.
        // "Computer Science"), not a separate degree field, so a required
        // engineering degree (B.Tech/B.E.) is satisfied by ANY department
        // in an engineering college; exact degree names are matched
        // literally where given (e.g. "MCA", "BCA", "M.Tech").
        String degree = pick(drive == null ? null : drive.getRequiredDegree(),
                company == null ? null : company.getRequiredDegree());
        if (hasText(degree)) {
            if (profile == null || !hasText(profile.getDepartment())) {
                checks.add(fail("Required Degree", degree, null, false));
            } else {
                boolean pass = containsIgnoreCase(profile.getDepartment(), degree)
                        || (isEngineeringUndergrad(degree) && hasText(profile.getDepartment()));
                checks.add(passFail("Required Degree", degree, profile.getDepartment(), pass));
            }
        }

        // Branch
        String branch = pick(drive == null ? null : drive.getRequiredBranch(),
                company == null ? null : company.getRequiredBranch());
        if (hasText(branch)) {
            if (profile == null || !hasText(profile.getBranch())) {
                checks.add(fail("Required Branch", branch, null, false));
            } else {
                checks.add(passFail("Required Branch", branch, profile.getBranch(),
                        containsIgnoreCase(profile.getBranch(), branch)));
            }
        }

        // Graduation year
        Integer gradYear = company == null ? null : company.getGraduationYear();
        if (gradYear != null) {
            if (profile == null || profile.getGraduationYear() == null) {
                checks.add(fail("Graduation Year", String.valueOf(gradYear), null, false));
            } else {
                checks.add(passFail("Graduation Year", String.valueOf(gradYear),
                        String.valueOf(profile.getGraduationYear()),
                        profile.getGraduationYear() <= gradYear));
            }
        }

        // Experience
        BigDecimal minExperience = company == null ? null : company.getMinimumExperience();
        if (minExperience != null) {
            if (profile == null || profile.getYearsOfExperience() == null) {
                checks.add(fail("Minimum Experience", fmt(minExperience), null, false));
            } else {
                checks.add(passFail("Minimum Experience", fmt(minExperience),
                        fmt(profile.getYearsOfExperience()),
                        profile.getYearsOfExperience().compareTo(minExperience) >= 0));
            }
        }

        // Required skills
        List<String> requiredSkills = drive == null ? new ArrayList<>() : drive.getRequiredSkills();
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            requiredSkills = company == null ? new ArrayList<>() : company.getRequiredSkills();
        }
        for (String skill : requiredSkills) {
            if (!hasText(skill)) continue;
            boolean has = studentSkills.stream().anyMatch(s -> normalize(s).equals(normalize(skill)));
            checks.add(new EligibilityDTO.RequirementCheck("Skill: " + skill, skill,
                    studentSkills.isEmpty() ? null : "present in profile/resume",
                    has, !studentSkills.isEmpty() || has));
        }

        return buildResult(checks);
    }

    private EligibilityDTO buildResult(List<EligibilityDTO.RequirementCheck> checks) {
        // Only VERIFIED failures count against the student. Unverified
        // (missing profile data) is never a pass and never a rejection -
        // it produces UNKNOWN, per sections 22-23.
        boolean anyVerifiedFailure = checks.stream().anyMatch(c -> c.verified() && !c.passed());
        boolean anyUnverified = checks.stream().anyMatch(c -> !c.verified());
        if (checks.isEmpty()) {
            return new EligibilityDTO(true, "ELIGIBLE", checks);
        }
        if (anyVerifiedFailure) {
            return new EligibilityDTO(false, "NOT_ELIGIBLE", checks);
        }
        if (anyUnverified) {
            return new EligibilityDTO(false, "UNKNOWN", checks);
        }
        return new EligibilityDTO(true, "ELIGIBLE", checks);
    }

    private EligibilityDTO.RequirementCheck passFail(String name, String required, String student, boolean passed) {
        return new EligibilityDTO.RequirementCheck(name, required, student, passed, true);
    }

    private EligibilityDTO.RequirementCheck fail(String name, String required, String student, boolean verified) {
        return new EligibilityDTO.RequirementCheck(name, required, student, false, verified);
    }

    private StudentProfile profileOf(Long userId) {
        return profileRepository.findByUserId(userId).orElse(null);
    }

    private Set<String> skillSet(Long userId, StudentProfile profile) {
        Set<String> skills = new LinkedHashSet<>();
        if (profile != null && profile.getSkills() != null) {
            skills.addAll(profile.getSkills());
        }
        resumeRepository.findFirstByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(userId).ifPresent(resume -> {
            for (ResumeSkill s : resumeSkillRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId())) {
                skills.add(s.getSkillName());
            }
        });
        return skills;
    }

    private static <T> T pick(T drive, T company) {
        return drive != null ? drive : company;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static boolean containsIgnoreCase(String haystack, String needle) {
        return haystack.toLowerCase(java.util.Locale.ROOT).contains(needle.toLowerCase(java.util.Locale.ROOT));
    }

    private static final Set<String> ENGINEERING_UNDERGRAD = Set.of(
            "b.tech", "btech", "b.e.", "be", "b.e", "bachelor of technology", "bachelor of engineering");

    private static boolean isEngineeringUndergrad(String degree) {
        return ENGINEERING_UNDERGRAD.contains(normalize(degree));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(java.util.Locale.ROOT).trim();
    }

    private static String fmt(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros().toPlainString();
    }
}
