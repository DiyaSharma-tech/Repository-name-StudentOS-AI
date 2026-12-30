package com.studentos.opportunity;

import com.studentos.opportunity.dto.OpportunityEligibilityDTO;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.entity.OpportunityRequirement;
import com.studentos.opportunity.repository.OpportunityRequirementRepository;
import com.studentos.placement.EligibilityService;
import com.studentos.placement.dto.EligibilityDTO;
import com.studentos.placement.entity.PlacementDrive;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Opportunity eligibility (US-OPP-07). The authoritative algorithm is the
 * Part 10 EligibilityService - the opportunity's requirements are mapped
 * onto a transient placement drive and evaluated by the same code path.
 * Opportunity-specific graduation-year and minimum-experience fields that
 * the drive shape does not carry are appended as checks in the same
 * verified/unverified conventions, so NOT_ELIGIBLE / UNKNOWN semantics
 * stay identical. AI never decides eligibility.
 */
@Service
public class OpportunityEligibilityService {

    private final EligibilityService eligibilityService;
    private final OpportunityRequirementRepository requirementRepository;
    private final ProfileRepository profileRepository;

    public OpportunityEligibilityService(EligibilityService eligibilityService,
                                         OpportunityRequirementRepository requirementRepository,
                                         ProfileRepository profileRepository) {
        this.eligibilityService = eligibilityService;
        this.requirementRepository = requirementRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional(readOnly = true)
    public OpportunityEligibilityDTO check(Long userId, Opportunity opportunity) {
        return check(userId, opportunity, profileRepository.findByUserId(userId).orElse(null), null);
    }

    @Transactional(readOnly = true)
    public OpportunityEligibilityDTO check(Long userId, Opportunity opportunity,
                                           StudentProfile profile, java.util.Set<String> studentSkills) {
        OpportunityRequirement requirement =
                requirementRepository.findByOpportunityId(opportunity.getId()).orElse(null);
        return check(userId, opportunity, profile, studentSkills, requirement);
    }

    /** Reuse a requirement already loaded by a batch matcher. */
    @Transactional(readOnly = true)
    public OpportunityEligibilityDTO check(Long userId, Opportunity opportunity,
                                           StudentProfile profile, java.util.Set<String> studentSkills,
                                           OpportunityRequirement requirement) {
        PlacementDrive transientDrive = new PlacementDrive();
        transientDrive.setMinimumCgpa(requirement == null ? null : requirement.getMinimumCgpa());
        transientDrive.setMaximumBacklogs(requirement == null ? null : requirement.getMaximumBacklogs());
        transientDrive.setRequiredDegree(requirement == null ? null : requirement.getRequiredDegree());
        transientDrive.setRequiredBranch(requirement == null ? null : requirement.getRequiredBranch());
        transientDrive.setRequiredSkills(requirement == null
                ? new ArrayList<>() : requirement.getRequiredSkills());

        EligibilityDTO base = eligibilityService.checkDrive(userId, transientDrive, profile, studentSkills);

        List<OpportunityEligibilityDTO.RequirementCheck> checks = new ArrayList<>();
        for (EligibilityDTO.RequirementCheck c : base.requirements()) {
            checks.add(new OpportunityEligibilityDTO.RequirementCheck(
                    c.name(), c.required(), c.student(), c.passed(), c.verified()));
        }

        Integer gradYear = requirement == null ? null : requirement.getGraduationYear();
        if (gradYear != null) {
            if (profile == null || profile.getGraduationYear() == null) {
                checks.add(fail("Graduation Year", String.valueOf(gradYear), null));
            } else {
                checks.add(new OpportunityEligibilityDTO.RequirementCheck(
                        "Graduation Year", String.valueOf(gradYear),
                        String.valueOf(profile.getGraduationYear()),
                        profile.getGraduationYear() <= gradYear, true));
            }
        }

        BigDecimal minExperience = requirement == null ? null : requirement.getMinimumExperience();
        if (minExperience != null) {
            if (profile == null || profile.getYearsOfExperience() == null) {
                checks.add(fail("Minimum Experience", fmt(minExperience), null));
            } else {
                checks.add(new OpportunityEligibilityDTO.RequirementCheck(
                        "Minimum Experience", fmt(minExperience), fmt(profile.getYearsOfExperience()),
                        profile.getYearsOfExperience().compareTo(minExperience) >= 0, true));
            }
        }

        return build(checks);
    }

    private OpportunityEligibilityDTO.RequirementCheck fail(String name, String required, String student) {
        return new OpportunityEligibilityDTO.RequirementCheck(name, required, student, false, false);
    }

    private OpportunityEligibilityDTO build(List<OpportunityEligibilityDTO.RequirementCheck> checks) {
        boolean anyVerifiedFailure = checks.stream().anyMatch(c -> c.verified() && !c.passed());
        boolean anyUnverified = checks.stream().anyMatch(c -> !c.verified());
        if (checks.isEmpty()) {
            return new OpportunityEligibilityDTO(true, "ELIGIBLE", checks);
        }
        if (anyVerifiedFailure) {
            return new OpportunityEligibilityDTO(false, "NOT_ELIGIBLE", checks);
        }
        if (anyUnverified) {
            return new OpportunityEligibilityDTO(false, "UNKNOWN", checks);
        }
        return new OpportunityEligibilityDTO(true, "ELIGIBLE", checks);
    }

    private static String fmt(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros().toPlainString();
    }
}
