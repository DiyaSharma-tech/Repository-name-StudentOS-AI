package com.studentos.opportunity;

import com.studentos.auth.User;
import com.studentos.opportunity.dto.OpportunityEligibilityDTO;
import com.studentos.opportunity.dto.OpportunityMatchDTO;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.entity.OpportunityRequirement;
import com.studentos.opportunity.repository.OpportunityRequirementRepository;
import com.studentos.placement.repository.CompanyRepository;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.ResumeAnalysisRepository;
import com.studentos.resume.ResumeProjectRepository;
import com.studentos.resume.ResumeRepository;
import com.studentos.resume.ResumeSkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OpportunityMatchServiceTest {

    @Mock private OpportunityEligibilityService eligibilityService;
    @Mock private OpportunityRequirementRepository requirementRepository;
    @Mock private ProfileRepository profileRepository;
    @Mock private ResumeRepository resumeRepository;
    @Mock private ResumeSkillRepository resumeSkillRepository;
    @Mock private ResumeAnalysisRepository resumeAnalysisRepository;
    @Mock private ResumeProjectRepository resumeProjectRepository;
    @Mock private CompanyRepository companyRepository;

    private OpportunityMatchService service;

    @BeforeEach
    void setup() {
        service = new OpportunityMatchService(
                eligibilityService, requirementRepository, profileRepository,
                resumeRepository, resumeSkillRepository, resumeAnalysisRepository,
                resumeProjectRepository, companyRepository,
                25, 25, 20, 15, 15
        );
    }

    @Test
    void usesOnlyActiveResumeForOpportunityMatch() {
        Long userId = 10L;
        Opportunity opp = new Opportunity();
        opp.setId(2L);
        opp.setTitle("Backend Engineer");
        OpportunityRequirement req = new OpportunityRequirement();
        req.setOpportunityId(2L);
        req.setRequiredSkills(List.of("Java"));
        when(requirementRepository.findByOpportunityId(2L)).thenReturn(Optional.of(req));
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(resumeRepository.findFirstByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(userId))
                .thenReturn(Optional.empty());
        when(eligibilityService.check(eq(userId), any())).thenReturn(
                new OpportunityEligibilityDTO(true, "ELIGIBLE", List.of()));

        OpportunityMatchDTO result = service.match(userId, opp);

        assertEquals(0, result.resumeMatch());
        org.mockito.Mockito.verify(resumeRepository)
                .findFirstByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(userId);
        org.mockito.Mockito.verify(resumeRepository, org.mockito.Mockito.never())
                .findFirstByUserIdOrderByCreatedAtDesc(userId);
    }

    @Test
    void calculatesSkillBreakdownCorrectly() {
        Long userId = 10L;
        User user = new User();
        user.setId(userId);

        Opportunity opp = new Opportunity();
        opp.setId(1L);
        opp.setTitle("Backend Engineer");

        OpportunityRequirement req = new OpportunityRequirement();
        req.setOpportunityId(1L);
        req.setRequiredSkills(List.of("Java", "Spring Boot", "MySQL", "Docker"));
        req.setPreferredSkills(List.of("Kubernetes"));

        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setSkills(List.of("Java", "Spring Boot", "MySQL"));
        profile.setCareerGoal("Backend Engineer");

        when(requirementRepository.findByOpportunityId(1L)).thenReturn(Optional.of(req));
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)).thenReturn(Optional.empty());
        when(eligibilityService.check(eq(userId), any())).thenReturn(
                new OpportunityEligibilityDTO(true, "ELIGIBLE", List.of())
        );

        OpportunityMatchDTO result = service.match(userId, opp);

        assertEquals(3, result.matchingSkills().size());
        assertTrue(result.matchingSkills().contains("java"));
        assertTrue(result.matchingSkills().contains("spring boot"));
        assertTrue(result.matchingSkills().contains("mysql"));

        assertEquals(1, result.missingSkills().size());
        assertTrue(result.missingSkills().contains("docker"));

        assertTrue(result.overallMatch() >= 60);
    }
}
