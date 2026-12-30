package com.studentos.opportunity;

import com.studentos.admin.AuditLogService;
import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ApiException;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.opportunity.dto.OpportunityEligibilityDTO;
import com.studentos.opportunity.dto.OpportunityMatchDTO;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.entity.OpportunityActivity;
import com.studentos.opportunity.entity.OpportunityApplication;
import com.studentos.opportunity.repository.OpportunityApplicationHistoryRepository;
import com.studentos.opportunity.repository.OpportunityApplicationRepository;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.placement.PlacementNotificationService;
import com.studentos.placement.repository.CompanyRepository;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeRepository;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OpportunityApplicationServiceTest {

    @Mock private OpportunityRepository opportunityRepository;
    @Mock private OpportunityApplicationRepository applicationRepository;
    @Mock private OpportunityApplicationHistoryRepository historyRepository;
    @Mock private OpportunityEligibilityService eligibilityService;
    @Mock private OpportunityMatchService matchService;
    @Mock private OpportunityActivityService activityService;
    @Mock private PlacementNotificationService notificationService;
    @Mock private OpportunityUrlValidator urlValidator;
    @Mock private OpportunityRateLimiter rateLimiter;
    @Mock private CompanyRepository companyRepository;
    @Mock private ResumeRepository resumeRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuditLogService auditLogService;

    private OpportunityApplicationService service;

    @BeforeEach
    void setup() {
        service = new OpportunityApplicationService(
                opportunityRepository, applicationRepository, historyRepository,
                eligibilityService, matchService, activityService, notificationService,
                urlValidator, rateLimiter, companyRepository, resumeRepository,
                userRepository, auditLogService
        );
    }

    @Test
    void applySuccessfullyWithValidResume() {
        Long userId = 100L;
        Long oppId = 1L;
        Long resumeId = 50L;

        Opportunity opp = new Opportunity();
        opp.setId(oppId);
        opp.setTitle("Software Engineer");
        opp.setStatus(Opportunity.Status.ACTIVE);
        opp.setApplicationDeadline(LocalDateTime.now().plusDays(10));

        Resume resume = new Resume();
        resume.setId(resumeId);
        resume.setUserId(userId);

        when(opportunityRepository.findById(oppId)).thenReturn(Optional.of(opp));
        when(eligibilityService.check(eq(userId), eq(opp)))
                .thenReturn(new OpportunityEligibilityDTO(true, "ELIGIBLE", List.of()));
        when(applicationRepository.existsByUserIdAndOpportunityId(userId, oppId)).thenReturn(false);
        when(resumeRepository.findById(resumeId)).thenReturn(Optional.of(resume));

        OpportunityApplication savedApp = new OpportunityApplication();
        savedApp.setId(999L);
        savedApp.setUserId(userId);
        savedApp.setOpportunityId(oppId);
        savedApp.setResumeId(resumeId);
        savedApp.setStatus(OpportunityApplication.Status.APPLIED);

        when(applicationRepository.save(any(OpportunityApplication.class))).thenReturn(savedApp);

        OpportunityApplicationService.ApplyResult result = service.apply(
                userId, oppId, new OpportunityApplicationService.ApplyRequest(resumeId, "I love coding")
        );

        assertNotNull(result);
        assertEquals(999L, result.applicationId());
        assertEquals("APPLIED", result.status());
        verify(notificationService).notify(eq(userId), eq("OPP_APPLIED"), anyString(), anyString(), eq(oppId));
        verify(activityService).record(eq(userId), eq(oppId), eq(OpportunityActivity.ActivityType.APPLIED));
    }

    @Test
    void rejectDuplicateApplication() {
        Long userId = 100L;
        Long oppId = 1L;

        Opportunity opp = new Opportunity();
        opp.setId(oppId);
        opp.setStatus(Opportunity.Status.ACTIVE);
        opp.setApplicationDeadline(LocalDateTime.now().plusDays(10));

        when(opportunityRepository.findById(oppId)).thenReturn(Optional.of(opp));
        when(eligibilityService.check(eq(userId), eq(opp)))
                .thenReturn(new OpportunityEligibilityDTO(true, "ELIGIBLE", List.of()));
        when(applicationRepository.existsByUserIdAndOpportunityId(userId, oppId)).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () ->
                service.apply(userId, oppId, null));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void rejectAnotherUsersResume() {
        Long userId = 100L;
        Long oppId = 1L;
        Long resumeId = 50L;

        Opportunity opp = new Opportunity();
        opp.setId(oppId);
        opp.setStatus(Opportunity.Status.ACTIVE);
        opp.setApplicationDeadline(LocalDateTime.now().plusDays(10));

        Resume resume = new Resume();
        resume.setId(resumeId);
        resume.setUserId(200L); // Different user

        when(opportunityRepository.findById(oppId)).thenReturn(Optional.of(opp));
        when(eligibilityService.check(eq(userId), eq(opp)))
                .thenReturn(new OpportunityEligibilityDTO(true, "ELIGIBLE", List.of()));
        when(applicationRepository.existsByUserIdAndOpportunityId(userId, oppId)).thenReturn(false);
        when(resumeRepository.findById(resumeId)).thenReturn(Optional.of(resume));

        ApiException ex = assertThrows(ApiException.class, () ->
                service.apply(userId, oppId, new OpportunityApplicationService.ApplyRequest(resumeId, "cover note")));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void rejectExpiredOpportunity() {
        Long userId = 100L;
        Long oppId = 1L;

        Opportunity opp = new Opportunity();
        opp.setId(oppId);
        opp.setStatus(Opportunity.Status.ACTIVE);
        opp.setApplicationDeadline(LocalDateTime.now().minusDays(1)); // expired

        when(opportunityRepository.findById(oppId)).thenReturn(Optional.of(opp));

        ApiException ex = assertThrows(ApiException.class, () ->
                service.apply(userId, oppId, null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void withdrawApplication() {
        Long userId = 100L;
        Long appId = 77L;

        OpportunityApplication app = new OpportunityApplication();
        app.setId(appId);
        app.setUserId(userId);
        app.setOpportunityId(1L);
        app.setStatus(OpportunityApplication.Status.APPLIED);

        when(applicationRepository.findByUserIdAndId(userId, appId)).thenReturn(Optional.of(app));
        when(applicationRepository.save(any(OpportunityApplication.class))).thenReturn(app);

        var dto = service.withdraw(userId, appId);
        assertEquals(OpportunityApplication.Status.WITHDRAWN, dto.status());
    }

    @Test
    void adminWithdrawalRecordsWithdrawalTimestamp() {
        Long appId = 89L;
        OpportunityApplication app = new OpportunityApplication();
        app.setId(appId);
        app.setUserId(100L);
        app.setOpportunityId(1L);
        app.setStatus(OpportunityApplication.Status.APPLIED);

        when(applicationRepository.findById(appId)).thenReturn(Optional.of(app));
        when(applicationRepository.save(any(OpportunityApplication.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(opportunityRepository.findById(1L)).thenReturn(Optional.empty());

        UserPrincipal admin = new UserPrincipal(1L, "admin@test.com", "ROLE_ADMIN", "ADMIN");
        service.updateStatusByAdmin(admin, appId, "WITHDRAWN", null);

        assertNotNull(app.getWithdrawnAt());
        verify(applicationRepository).save(app);
    }

    @Test
    void adminSelectionRecordsReviewTimestamp() {
        Long appId = 90L;
        OpportunityApplication app = new OpportunityApplication();
        app.setId(appId);
        app.setUserId(100L);
        app.setOpportunityId(1L);
        app.setStatus(OpportunityApplication.Status.OFFERED);

        when(applicationRepository.findById(appId)).thenReturn(Optional.of(app));
        when(applicationRepository.save(any(OpportunityApplication.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(opportunityRepository.findById(1L)).thenReturn(Optional.empty());

        UserPrincipal admin = new UserPrincipal(1L, "admin@test.com", "ROLE_ADMIN", "ADMIN");
        service.updateStatusByAdmin(admin, appId, "SELECTED", null);

        assertNotNull(app.getReviewedAt());
        verify(applicationRepository).save(app);
    }

    @Test
    void adminStatusTransitionValidation() {
        Long appId = 88L;
        OpportunityApplication app = new OpportunityApplication();
        app.setId(appId);
        app.setUserId(100L);
        app.setOpportunityId(1L);
        app.setStatus(OpportunityApplication.Status.REJECTED);

        when(applicationRepository.findById(appId)).thenReturn(Optional.of(app));

        UserPrincipal admin = new UserPrincipal(1L, "admin@test.com", "ROLE_ADMIN", "ADMIN");

        // REJECTED -> OFFERED is not a valid direct transition
        ApiException ex = assertThrows(ApiException.class, () ->
                service.updateStatusByAdmin(admin, appId, "OFFERED", "Remark"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }
}
