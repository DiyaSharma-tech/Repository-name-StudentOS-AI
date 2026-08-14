package com.studentos.ai.service;

import com.studentos.ai.dto.AIActionConfirmResponse;
import com.studentos.coding.CodingProgress;
import com.studentos.coding.CodingProgressRepository;
import com.studentos.coding.CodingSubmissionRepository;
import com.studentos.community.CommunityService;
import com.studentos.interview.service.InterviewAnalyticsService;
import com.studentos.news.NewsSearchService;
import com.studentos.opportunity.OpportunityApplicationService;
import com.studentos.opportunity.OpportunitySearchService;
import com.studentos.opportunity.repository.SavedOpportunityRepository;
import com.studentos.placement.PlacementNotificationService;
import com.studentos.placement.PlacementService;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeAnalysis;
import com.studentos.resume.ResumeAnalysisRepository;
import com.studentos.resume.ResumeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AIToolServiceTest {

    @Mock private ProfileRepository profileRepository;
    @Mock private ResumeRepository resumeRepository;
    @Mock private ResumeAnalysisRepository resumeAnalysisRepository;
    @Mock private CodingProgressRepository codingProgressRepository;
    @Mock private CodingSubmissionRepository codingSubmissionRepository;
    @Mock private com.studentos.classroom.ProgressService classroomProgressService;
    @Mock private InterviewAnalyticsService interviewAnalyticsService;
    @Mock private OpportunitySearchService opportunitySearchService;
    @Mock private OpportunityApplicationService opportunityApplicationService;
    @Mock private SavedOpportunityRepository savedOpportunityRepository;
    @Mock private NewsSearchService newsSearchService;
    @Mock private CommunityService communityService;
    @Mock private PlacementService placementService;
    @Mock private PlacementNotificationService notificationService;

    private AIToolService toolService;

    @BeforeEach
    void setup() {
        toolService = new AIToolService(
                profileRepository, resumeRepository, resumeAnalysisRepository,
                codingProgressRepository, codingSubmissionRepository,
                classroomProgressService, interviewAnalyticsService,
                opportunitySearchService, opportunityApplicationService,
                savedOpportunityRepository, newsSearchService, communityService,
                placementService, notificationService
        );
    }

    @Test
    void getStudentProfileReturnsProfileData() {
        Long userId = 1L;
        StudentProfile p = new StudentProfile();
        p.setCollege("IIT Bombay");
        p.setCareerGoal("AI Engineer");
        p.setSkills(List.of("Python", "Java"));

        when(profileRepository.findByUserId(userId)).thenReturn(Optional.of(p));

        Map<String, Object> res = toolService.getStudentProfile(userId);
        assertNotNull(res);
        assertEquals("IIT Bombay", res.get("college"));
        assertEquals("AI Engineer", res.get("careerGoal"));
    }

    @Test
    void getATSScoreReturnsLatestAnalysis() {
        Long userId = 1L;
        Resume r = new Resume();
        r.setId(10L);
        r.setTitle("Software Resume");

        ResumeAnalysis a = new ResumeAnalysis();
        a.setAtsScore(85);
        a.setSuggestions("Strong project descriptions");

        when(resumeRepository.findByUserIdOrderByUpdatedAtDesc(userId)).thenReturn(List.of(r));
        when(resumeAnalysisRepository.findFirstByResumeIdOrderByAnalyzedAtDesc(10L)).thenReturn(Optional.of(a));

        Map<String, Object> res = toolService.getATSScore(userId);
        assertNotNull(res);
        assertEquals(85, res.get("atsScore"));
        assertEquals("Strong project descriptions", res.get("feedback"));
    }

    @Test
    void executeConsequentialActionApplyOpportunity() {
        Long userId = 1L;
        Long oppId = 100L;

        OpportunityApplicationService.ApplyResult applyResult = new OpportunityApplicationService.ApplyResult(
                50L, "SUBMITTED", null
        );

        when(opportunityApplicationService.apply(eq(userId), eq(oppId), any())).thenReturn(applyResult);

        AIActionConfirmResponse resp = toolService.executeConsequentialAction(
                userId, "APPLY_OPPORTUNITY", Map.of("opportunityId", oppId, "notes", "Excited for this role")
        );

        assertNotNull(resp);
        assertTrue(resp.success());
        assertEquals(50L, resp.referenceId());
    }

    @Test
    void executeConsequentialActionUpdateCareerGoal() {
        Long userId = 1L;
        StudentProfile p = new StudentProfile();

        when(profileRepository.findByUserId(userId)).thenReturn(Optional.of(p));

        AIActionConfirmResponse resp = toolService.executeConsequentialAction(
                userId, "UPDATE_CAREER_GOAL", Map.of("careerGoal", "Cloud Solutions Architect")
        );

        assertTrue(resp.success());
        assertEquals("Cloud Solutions Architect", p.getCareerGoal());
        verify(profileRepository).save(p);
    }
}
