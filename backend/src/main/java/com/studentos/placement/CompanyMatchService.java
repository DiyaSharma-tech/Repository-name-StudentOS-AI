package com.studentos.placement;

import com.studentos.common.ResourceNotFoundException;
import com.studentos.placement.dto.CompanyMatchDTO;
import com.studentos.placement.dto.PlacementReadinessDTO;
import com.studentos.placement.entity.Company;
import com.studentos.placement.entity.CompanyRequirement;
import com.studentos.placement.repository.CompanyRepository;
import com.studentos.placement.repository.CompanyRequirementRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.profile.ProfileRepository;
import com.studentos.resume.ResumeRepository;
import com.studentos.resume.ResumeSkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Company match score (US-PLACE-14, sections 41-44).
 *
 * matchScore is a weighted heuristic - never a hiring prediction and never
 * an eligibility decision. Eligibility always comes from EligibilityService;
 * the score only ranks how well the student's current artifacts line up
 * with the company's requirements.
 */
@Service
public class CompanyMatchService {

    private final CompanyRepository companyRepository;
    private final CompanyRequirementRepository requirementRepository;
    private final ProfileRepository profileRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeSkillRepository resumeSkillRepository;
    private final EligibilityService eligibilityService;
    private final PlacementReadinessService readinessService;

    public CompanyMatchService(CompanyRepository companyRepository,
                               CompanyRequirementRepository requirementRepository,
                               ProfileRepository profileRepository,
                               ResumeRepository resumeRepository,
                               ResumeSkillRepository resumeSkillRepository,
                               EligibilityService eligibilityService,
                               PlacementReadinessService readinessService) {
        this.companyRepository = companyRepository;
        this.requirementRepository = requirementRepository;
        this.profileRepository = profileRepository;
        this.resumeRepository = resumeRepository;
        this.resumeSkillRepository = resumeSkillRepository;
        this.eligibilityService = eligibilityService;
        this.readinessService = readinessService;
    }

    @Transactional
    public CompanyMatchDTO match(Long userId, Long companyId) {
        Company company = companyRepository.findById(companyId)
                .filter(Company::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        CompanyRequirement requirement = requirementRepository.findByCompanyId(companyId).orElse(null);

        Set<String> studentSkills = skillSet(userId);
        List<String> required = requirement == null || requirement.getRequiredSkills() == null
                ? List.of() : requirement.getRequiredSkills();
        List<String> missing = required.stream()
                .filter(skill -> studentSkills.stream()
                        .noneMatch(s -> normalize(s).equals(normalize(skill))))
                .toList();
        int skillMatch = required.isEmpty() ? 100
                : Math.round((required.size() - missing.size()) * 100f / required.size());

        PlacementReadinessDTO readiness = readinessService.computeAndPersist(userId);
        int resumeMatch = readiness.available() ? readiness.resumeScore() : 0;
        int codingReadiness = readiness.available() ? readiness.codingScore() : 0;
        int interviewReadiness = readiness.available() ? readiness.interviewScore() : 0;

        int matchScore;
        if (readiness.available()) {
            matchScore = Math.round(0.4f * skillMatch + 0.2f * resumeMatch
                    + 0.2f * codingReadiness + 0.2f * interviewReadiness);
        } else {
            matchScore = skillMatch;
        }
        return new CompanyMatchDTO(matchScore,
                eligibilityService.checkCompany(userId, companyId).status(),
                skillMatch, resumeMatch, codingReadiness, interviewReadiness, missing);
    }

    private Set<String> skillSet(Long userId) {
        Set<String> skills = new LinkedHashSet<>();
        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        if (profile != null && profile.getSkills() != null) {
            skills.addAll(profile.getSkills());
        }
        resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId).ifPresent(resume ->
                resumeSkillRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId())
                        .forEach(s -> skills.add(s.getSkillName())));
        return skills;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(java.util.Locale.ROOT).trim();
    }
}
