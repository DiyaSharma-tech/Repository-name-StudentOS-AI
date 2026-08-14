package com.studentos.career;

import com.studentos.ai.provider.AIProvider;
import com.studentos.classroom.ProgressService;
import com.studentos.classroom.dto.ClassroomProgressDTO;
import com.studentos.coding.CodingSubmissionRepository;
import com.studentos.coding.CodingTopicProgressRepository;
import com.studentos.interview.dto.InterviewAnalyticsDTO;
import com.studentos.interview.service.InterviewAnalyticsService;
import com.studentos.opportunity.OpportunityMatchService;
import com.studentos.opportunity.OpportunityRecommendationService;
import com.studentos.opportunity.entity.OpportunityApplication;
import com.studentos.opportunity.repository.OpportunityApplicationRepository;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.placement.PlacementService;
import com.studentos.portfolio.PortfolioDtos;
import com.studentos.portfolio.PortfolioService;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeAnalysisRepository;
import com.studentos.resume.ResumeProjectRepository;
import com.studentos.resume.ResumeRepository;
import com.studentos.resume.ResumeSkill;
import com.studentos.resume.ResumeSkillRepository;
import com.studentos.studyplan.StudyPlannerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CareerCopilotServiceTest {

    @Mock private ProfileRepository profileRepository;
    @Mock private ProgressService progressService;
    @Mock private CodingSubmissionRepository codingSubmissionRepository;
    @Mock private CodingTopicProgressRepository codingTopicProgressRepository;
    @Mock private ResumeRepository resumeRepository;
    @Mock private ResumeSkillRepository resumeSkillRepository;
    @Mock private ResumeProjectRepository resumeProjectRepository;
    @Mock private ResumeAnalysisRepository resumeAnalysisRepository;
    @Mock private InterviewAnalyticsService interviewAnalyticsService;
    @Mock private PlacementService placementService;
    @Mock private OpportunityRecommendationService opportunityRecommendationService;
    @Mock private OpportunityMatchService opportunityMatchService;
    @Mock private OpportunityRepository opportunityRepository;
    @Mock private OpportunityApplicationRepository applicationRepository;
    @Mock private StudyPlannerService studyPlannerService;
    @Mock private PortfolioService portfolioService;
    @Mock private AIProvider aiProvider;

    private CareerCopilotService service;

    @BeforeEach
    void setup() {
        service = new CareerCopilotService(profileRepository, progressService, codingSubmissionRepository,
                codingTopicProgressRepository, resumeRepository, resumeSkillRepository, resumeProjectRepository,
                resumeAnalysisRepository, interviewAnalyticsService, placementService, opportunityRecommendationService,
                opportunityMatchService, opportunityRepository, applicationRepository, studyPlannerService, portfolioService, aiProvider);
        baseline(7L);
    }

    @Test
    void insufficientEvidenceDoesNotFabricateReadinessScore() {
        CareerDtos.CareerResponse response = service.build(7L);

        assertNull(response.readiness().overall());
        assertEquals(CareerDtos.ReadinessState.NOT_READY, response.readiness().state());
        assertEquals("Upload or build your resume", response.nextBestAction().title());
    }

    @Test
    void backendTargetRoleReportsMissingSkillsFromKnownRequirements() {
        StudentProfile profile = profile("Backend Developer", "Java", "SQL");
        when(profileRepository.findByUserId(7L)).thenReturn(Optional.of(profile));

        CareerDtos.SkillGapView gap = service.build(7L).skillGap();

        assertTrue(gap.developingSkills().contains("Java"));
        assertTrue(gap.developingSkills().contains("SQL"));
        assertTrue(gap.missingSkills().contains("Spring Boot"));
        assertTrue(gap.missingSkills().contains("REST API"));
    }

    @Test
    void realResumeAndCodingSignalsProduceReadinessScore() {
        StudentProfile profile = profile("Backend Developer", "Java", "SQL", "Spring Boot");
        Resume resume = resume(91, 82);
        when(profileRepository.findByUserId(7L)).thenReturn(Optional.of(profile));
        when(resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(7L)).thenReturn(Optional.of(resume));
        when(resumeAnalysisRepository.findFirstByResumeIdOrderByAnalyzedAtDesc(1L)).thenReturn(Optional.empty());
        when(resumeSkillRepository.findByResumeIdOrderByDisplayOrderAsc(1L)).thenReturn(List.of(skill("Java"), skill("SQL"), skill("Spring Boot")));
        when(resumeProjectRepository.findByResumeIdOrderByDisplayOrderAsc(1L)).thenReturn(List.of());
        when(codingSubmissionRepository.countSolvedByUserId(7L)).thenReturn(15L);
        when(codingSubmissionRepository.countAttemptedByUserId(7L)).thenReturn(5L);

        CareerDtos.CareerResponse response = service.build(7L);

        assertNotNull(response.readiness().overall());
        assertTrue(response.readiness().overall() >= 70);
        assertTrue(response.resume().available());
        assertEquals(75, response.coding().successRate());
    }

    @Test
    void interviewStageApplicationBecomesHighestPriorityAction() {
        OpportunityApplication app = new OpportunityApplication();
        app.setUserId(7L);
        app.setOpportunityId(99L);
        app.setStatus(OpportunityApplication.Status.INTERVIEW);
        when(applicationRepository.findByUserIdOrderByAppliedAtDesc(7L)).thenReturn(List.of(app));

        CareerDtos.CareerResponse response = service.build(7L);

        assertEquals("Complete a mock interview", response.nextBestAction().title());
        assertEquals("INTERVIEW", response.nextBestAction().type());
    }

    @Test
    void askUsesDeterministicFallbackWhenProviderDisabled() {
        when(aiProvider.isEnabled()).thenReturn(false);

        CareerDtos.AskResponse response = service.ask(7L, "What should I do next?");

        assertFalse(response.aiUsed());
        assertTrue(response.answer().contains("Next:"));
        assertFalse(response.actions().isEmpty());
    }

    private void baseline(Long userId) {
        when(progressService.getOverallProgress(userId)).thenReturn(new ClassroomProgressDTO(0, 0, 0, List.of()));
        when(resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)).thenReturn(Optional.empty());
        when(interviewAnalyticsService.getAnalytics(userId)).thenReturn(InterviewAnalyticsDTO.empty());
        when(placementService.getForUser(userId)).thenReturn(Optional.empty());
        when(codingSubmissionRepository.countSolvedByUserId(userId)).thenReturn(0L);
        when(codingSubmissionRepository.countAttemptedByUserId(userId)).thenReturn(0L);
        when(codingTopicProgressRepository.findByUserId(userId)).thenReturn(List.of());
        when(opportunityRecommendationService.recommend(userId, 3)).thenReturn(List.of());
        when(opportunityRecommendationService.recommend(userId, 5)).thenReturn(List.of());
        when(applicationRepository.findByUserIdOrderByAppliedAtDesc(userId)).thenReturn(List.of());
        when(portfolioService.projectSkillEvidence(userId)).thenReturn(List.of());
        when(portfolioService.summary(userId)).thenReturn(new PortfolioDtos.PortfolioSummary(
                0, 0, 0, 0, 0, 0, null,
                "Build your first project portfolio.", List.of(), java.util.Map.of(), java.util.Map.of(), List.of()));
        lenient().when(portfolioService.roleGap(userId, "Not configured")).thenReturn("Add at least one completed project to provide practical evidence.");
        lenient().when(portfolioService.roleGap(userId, "Backend Developer")).thenReturn("Add at least one completed project to provide practical evidence.");
    }

    private StudentProfile profile(String goal, String... skills) {
        StudentProfile profile = new StudentProfile();
        profile.setCareerGoal(goal);
        profile.setBranch("CSE");
        profile.setSemester(6);
        profile.setSkills(List.of(skills));
        return profile;
    }

    private Resume resume(int score, int ats) {
        Resume resume = new Resume();
        resume.setId(1L);
        resume.setUserId(7L);
        resume.setScore(score);
        resume.setAtsScore(ats);
        return resume;
    }

    private ResumeSkill skill(String name) {
        ResumeSkill skill = new ResumeSkill();
        skill.setResumeId(1L);
        skill.setSkillName(name);
        return skill;
    }
}
