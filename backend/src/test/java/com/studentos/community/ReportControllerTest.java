package com.studentos.community;

import com.studentos.community.dto.ReportContentRequest;
import com.studentos.community.entity.Report;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportControllerTest {

    @Mock private CommunityService communityService;

    private ReportController controller;
    private UserPrincipal principal;

    @BeforeEach
    void setup() {
        controller = new ReportController(communityService);
        principal = new UserPrincipal(1L, "Student User", "student@test.com", "ROLE_STUDENT");
    }

    @Test
    void submitReportCallsService() {
        ReportContentRequest req = new ReportContentRequest(Report.TargetType.POST, 10L, "Spam message");
        Report report = new Report();

        when(communityService.reportContent(1L, Report.TargetType.POST, 10L, "Spam message")).thenReturn(report);

        var res = controller.report(principal, req);
        assertNotNull(res);
        assertTrue(res.success());
        verify(communityService).reportContent(1L, Report.TargetType.POST, 10L, "Spam message");
    }
}
