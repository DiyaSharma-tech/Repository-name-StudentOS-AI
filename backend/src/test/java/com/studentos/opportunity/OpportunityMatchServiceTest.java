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
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;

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

        when(requirementRepository.findByOpportunityIdIn(anyCollection())).thenReturn(List.of(req));
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(resumeRepository.findFirstByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(userId)).thenReturn(Optional.empty());
        when(eligibilityService.check(eq(userId), any(), any(StudentProfile.class), anySet())).thenReturn(
                new OpportunityEligibilityDTO(true, "ELIGIBLE", List.of())
        );

        Opportunity second = new Opportunity();
        second.setId(2L);
        second.setTitle("Java Developer Intern");
        var batch = service.matchAll(userId, List.of(opp, second));
        OpportunityMatchDTO result = batch.get(opp.getId());
        assertEquals(2, batch.size());

        assertEquals(3, result.matchingSkills().size());
        assertTrue(result.matchingSkills().contains("java"));
        assertTrue(result.matchingSkills().contains("spring boot"));
        assertTrue(result.matchingSkills().contains("mysql"));

        assertEquals(1, result.missingSkills().size());
        assertTrue(result.missingSkills().contains("docker"));

        assertTrue(result.overallMatch() >= 60);

        verify(profileRepository, times(1)).findByUserId(userId);
        verify(resumeRepository, times(1))
                .findFirstByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(userId);
        verify(resumeSkillRepository, never()).findByResumeIdOrderByDisplayOrderAsc(any());
    }
}
