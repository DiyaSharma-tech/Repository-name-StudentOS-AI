package com.studentos.opportunity;

import com.studentos.common.ApiResponse;
import com.studentos.opportunity.controller.ApplicationController;
import com.studentos.opportunity.dto.OpportunityApplicationDTO;
import com.studentos.opportunity.entity.OpportunityApplication;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationControllerTest {

    @Mock private OpportunityApplicationService applicationService;

    private ApplicationController controller;

    @BeforeEach
    void setup() {
        controller = new ApplicationController(applicationService);
    }

    @Test
    void returnsMyApplications() {
        UserPrincipal principal = new UserPrincipal(42L, "student@test.com", "ROLE_STUDENT", "STUDENT");
        OpportunityApplicationDTO dto = new OpportunityApplicationDTO(
                1L, 10L, "Java Engineer", "TechCorp",
                OpportunityApplication.Status.APPLIED, LocalDateTime.now(), LocalDateTime.now(),
                "Notes", 85, LocalDateTime.now().plusDays(5), 5L, "Next", List.of()
        );

        when(applicationService.listFor(42L)).thenReturn(List.of(dto));

        ApiResponse<List<OpportunityApplicationDTO>> response = controller.myApplications(principal);

        assertNotNull(response);
        assertEquals(1, response.data().size());
        assertEquals("Java Engineer", response.data().get(0).opportunityTitle());
        verify(applicationService).listFor(42L);
    }

    @Test
    void withdrawsApplication() {
        UserPrincipal principal = new UserPrincipal(42L, "student@test.com", "ROLE_STUDENT", "STUDENT");
        OpportunityApplicationDTO dto = new OpportunityApplicationDTO(
                1L, 10L, "Java Engineer", "TechCorp",
                OpportunityApplication.Status.WITHDRAWN, LocalDateTime.now(), LocalDateTime.now(),
                "Withdrawn", 85, LocalDateTime.now().plusDays(5), 5L, "Next", List.of()
        );

        when(applicationService.withdraw(42L, 1L)).thenReturn(dto);

        ApiResponse<OpportunityApplicationDTO> response = controller.withdrawApplication(principal, 1L);

        assertNotNull(response);
        assertEquals(OpportunityApplication.Status.WITHDRAWN, response.data().status());
        verify(applicationService).withdraw(42L, 1L);
    }
}
