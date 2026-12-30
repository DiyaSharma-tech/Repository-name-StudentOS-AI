package com.studentos.opportunity;

import com.studentos.auth.User;
import com.studentos.opportunity.dto.OpportunityEligibilityDTO;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.entity.OpportunityRequirement;
import com.studentos.opportunity.repository.OpportunityRequirementRepository;
import com.studentos.placement.EligibilityService;
import com.studentos.placement.dto.EligibilityDTO;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OpportunityEligibilityServiceTest {

    @Mock private EligibilityService eligibilityService;
    @Mock private OpportunityRequirementRepository requirementRepository;
    @Mock private ProfileRepository profileRepository;

    private OpportunityEligibilityService service;

    @BeforeEach
    void setup() {
        service = new OpportunityEligibilityService(eligibilityService, requirementRepository, profileRepository);
    }

    @Test
    void studentPassesAllCriteria() {
        Long userId = 10L;
        User user = new User();
        user.setId(userId);

        Opportunity opp = new Opportunity();
        opp.setId(1L);

        OpportunityRequirement req = new OpportunityRequirement();
        req.setOpportunityId(1L);
        req.setGraduationYear(2027);
        req.setMinimumExperience(new BigDecimal("1.0"));

        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setGraduationYear(2026); // <= 2027
        profile.setYearsOfExperience(new BigDecimal("1.5")); // >= 1.0

        when(requirementRepository.findByOpportunityId(1L)).thenReturn(Optional.of(req));
        when(eligibilityService.checkDrive(eq(userId), any(), any(StudentProfile.class), anySet())).thenReturn(
                new EligibilityDTO(true, "ELIGIBLE", List.of(
                        new EligibilityDTO.RequirementCheck("CGPA", "7.5", "8.2", true, true)
                ))
        );
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));

        OpportunityEligibilityDTO result = service.check(userId, opp);

        assertTrue(result.eligible());
        assertEquals("ELIGIBLE", result.status());
    }

    @Test
    void studentFailsGraduationYear() {
        Long userId = 10L;
        User user = new User();
        user.setId(userId);

        Opportunity opp = new Opportunity();
        opp.setId(1L);

        OpportunityRequirement req = new OpportunityRequirement();
        req.setOpportunityId(1L);
        req.setGraduationYear(2025);

        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setGraduationYear(2028); // > 2025 (ineligible)

        when(requirementRepository.findByOpportunityId(1L)).thenReturn(Optional.of(req));
        when(eligibilityService.checkDrive(eq(userId), any())).thenReturn(
                new EligibilityDTO(true, "ELIGIBLE", List.of())
        );
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));

        OpportunityEligibilityDTO result = service.check(userId, opp);

        assertFalse(result.eligible());
        assertEquals("NOT_ELIGIBLE", result.status());
    }

    @Test
    void reusesPreloadedRequirementWithoutQueryingRepository() {
        Long userId = 10L;
        Opportunity opp = new Opportunity();
        opp.setId(1L);
        OpportunityRequirement req = new OpportunityRequirement();
        req.setOpportunityId(1L);
        req.setGraduationYear(2027);
        StudentProfile profile = new StudentProfile();
        profile.setGraduationYear(2026);

        when(eligibilityService.checkDrive(eq(userId), any(), any(StudentProfile.class), anySet()))
                .thenReturn(new EligibilityDTO(true, "ELIGIBLE", List.of()));

        OpportunityEligibilityDTO result = service.check(userId, opp, profile, java.util.Set.of("java"), req);

        assertTrue(result.eligible());
        org.mockito.Mockito.verifyNoInteractions(requirementRepository);
        org.mockito.Mockito.verifyNoInteractions(profileRepository);
    }
}
