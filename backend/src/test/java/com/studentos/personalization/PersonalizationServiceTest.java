package com.studentos.personalization;

import com.studentos.ai.context.StudentAIContext;
import com.studentos.opportunity.OpportunityRecommendationService;
import com.studentos.opportunity.entity.OpportunityApplication;
import com.studentos.opportunity.repository.OpportunityApplicationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PersonalizationServiceTest {

    private com.studentos.ai.context.StudentContextService contextService;
    private OpportunityApplicationRepository applicationRepository;
    private OpportunityRecommendationService opportunityRecommendationService;
    private PersonalizationService service;

    @BeforeEach
    void setUp() {
        contextService = mock(com.studentos.ai.context.StudentContextService.class);
        applicationRepository = mock(OpportunityApplicationRepository.class);
        opportunityRecommendationService = mock(OpportunityRecommendationService.class);
        service = new PersonalizationService(contextService, applicationRepository, opportunityRecommendationService);

        when(applicationRepository.findByUserIdOrderByAppliedAtDesc(1L)).thenReturn(List.of());
        when(opportunityRecommendationService.recommend(eq(1L), anyInt())).thenReturn(List.of());
    }

    @Test
    void recommendsDsaForBackendStudentWithLowCoding() {
        when(contextService.build(1L)).thenReturn(context(
                profile(List.of("Java", "SQL"), "Backend Developer", "Google", "CSE", 5),
                classroom(80, List.of(subject("Java", 90), subject("DBMS", 75))),
                coding(2, 4),
                resume(true, 82, 80),
                interview(true, 76),
                placement(true, 65, 70, 72)
        ));

        var result = service.build(1L);

        assertEquals("CODING", result.currentFocus().area());
        assertEquals("Improve DSA readiness", result.currentFocus().title());
        assertTrue(result.nextBestAction().title().contains("DSA")
                || result.nextBestAction().title().contains("coding"));
        assertTrue(result.weakAreas().stream().anyMatch(w -> "DSA".equals(w.area())));
    }

    @Test
    void recommendsResumeImprovementWhenCodingIsStrongButResumeIsLow() {
        when(contextService.build(1L)).thenReturn(context(
                profile(List.of("Java", "SQL", "Spring Boot"), "Backend Developer", "Google", "CSE", 5),
                classroom(85, List.of(subject("Java", 90), subject("DBMS", 80))),
                coding(30, 36),
                resume(true, 58, 55),
                interview(true, 78),
                placement(true, 68, 82, 55)
        ));

        var result = service.build(1L);

        assertEquals("RESUME", result.currentFocus().area());
        assertEquals("Improve Resume", result.currentFocus().title());
        assertTrue(result.resumeActions().stream().anyMatch(a -> a.title().contains("ATS")));
    }

    @Test
    void recommendsInterviewPrepWhenApplicationIsInInterviewStatus() {
        OpportunityApplication application = new OpportunityApplication();
        application.setUserId(1L);
        application.setOpportunityId(10L);
        application.setStatus(OpportunityApplication.Status.INTERVIEW);
        when(applicationRepository.findByUserIdOrderByAppliedAtDesc(1L)).thenReturn(List.of(application));
        when(contextService.build(1L)).thenReturn(context(
                profile(List.of("Java", "SQL"), "Backend Developer", "Google", "CSE", 5),
                classroom(80, List.of(subject("Java", 80))),
                coding(20, 24),
                resume(true, 82, 80),
                interview(true, 75),
                placement(true, 75, 80, 82)
        ));

        var result = service.build(1L);

        assertEquals("INTERVIEW", result.currentFocus().area());
        assertTrue(result.interviewActions().stream()
                .anyMatch(a -> a.why().contains("INTERVIEW status")));
    }

    @Test
    void recommendsResumeUploadWhenNoResumeExists() {
        when(contextService.build(1L)).thenReturn(context(
                profile(List.of("Java", "SQL"), "Backend Developer", "Google", "CSE", 5),
                classroom(70, List.of(subject("Java", 70))),
                coding(12, 15),
                resume(false, null, null),
                interview(true, 74),
                placement(false, null, null, null)
        ));

        var result = service.build(1L);

        assertEquals("RESUME", result.currentFocus().area());
        assertTrue(result.nextBestAction().title().contains("resume"));
    }

    @Test
    void recommendsOnboardingForNewIncompleteAccount() {
        when(contextService.build(1L)).thenReturn(context(
                profile(List.of(), null, null, null, null),
                classroom(0, List.of()),
                coding(0, 0),
                resume(false, null, null),
                interview(false, null),
                placement(false, null, null, null)
        ));

        var result = service.build(1L);

        assertTrue(result.weakAreas().stream().anyMatch(w -> "AI Identity".equals(w.area())));
        assertEquals("ONBOARDING", result.nextBestAction().type());
    }

    private StudentAIContext context(
            StudentAIContext.ProfileInfo profile,
            StudentAIContext.ClassroomInfo classroom,
            StudentAIContext.CodingInfo coding,
            StudentAIContext.ResumeInfo resume,
            StudentAIContext.InterviewInfo interview,
            StudentAIContext.PlacementInfo placement) {
        return new StudentAIContext(profile, classroom, coding,
                new StudentAIContext.RoadmapInfo(false, null, 0, 0, 0, null, null, null),
                resume, placement, interview, List.of(), List.of());
    }

    private StudentAIContext.ProfileInfo profile(List<String> skills, String careerGoal, String dreamCompany,
                                                 String branch, Integer semester) {
        return new StudentAIContext.ProfileInfo("Rishi", careerGoal, dreamCompany, "Demo College",
                "Computer Science", branch, semester, skills, List.of("Backend"), List.of(), List.of());
    }

    private StudentAIContext.ClassroomInfo classroom(int overall, List<StudentAIContext.SubjectInfo> subjects) {
        long completed = subjects.stream().mapToLong(StudentAIContext.SubjectInfo::completed).sum();
        long total = subjects.stream().mapToLong(StudentAIContext.SubjectInfo::total).sum();
        return new StudentAIContext.ClassroomInfo(overall, completed, total, subjects);
    }

    private StudentAIContext.SubjectInfo subject(String name, int progress) {
        return new StudentAIContext.SubjectInfo(name, progress, progress / 10, 10);
    }

    private StudentAIContext.CodingInfo coding(long solved, long attempted) {
        return new StudentAIContext.CodingInfo(solved, attempted, 0, 1, 0,
                List.of(new StudentAIContext.TopicInfo("ARRAYS", (int) Math.min(solved, 3))));
    }

    private StudentAIContext.ResumeInfo resume(boolean hasResume, Integer score, Integer ats) {
        return new StudentAIContext.ResumeInfo(hasResume, hasResume ? "ANALYZED" : null,
                score, ats, ats != null && ats < 75 ? List.of("Spring Boot") : List.of(), List.of("Java"));
    }

    private StudentAIContext.InterviewInfo interview(boolean hasAttempts, Integer average) {
        return new StudentAIContext.InterviewInfo(hasAttempts, hasAttempts ? 1 : 0,
                average, average, average, hasAttempts ? "Recorded interview performance" : "No attempts");
    }

    private StudentAIContext.PlacementInfo placement(boolean available, Integer overall, Integer dsa, Integer resume) {
        return new StudentAIContext.PlacementInfo(available, overall, dsa, 70, resume, 70, 70);
    }
}
