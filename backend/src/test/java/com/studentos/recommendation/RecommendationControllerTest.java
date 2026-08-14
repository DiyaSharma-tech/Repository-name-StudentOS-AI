package com.studentos.recommendation;

import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecommendationControllerTest {

    @Mock private RecommendationService recommendationService;

    private RecommendationController controller;
    private UserPrincipal principal;

    @BeforeEach
    void setUp() {
        controller = new RecommendationController(recommendationService);
        principal = new UserPrincipal(1L, "Student User", "student@test.com", "ROLE_STUDENT");
    }

    @Test
    void testGetUnifiedEndpoint() {
        when(recommendationService.getUnifiedRecommendations(1L)).thenReturn(
                new RecommendationDtos.UnifiedRecommendationResponse(
                        null, Collections.emptyList(), Collections.emptyList(),
                        Collections.emptyList(), Collections.emptyList(), null, Collections.emptyList()
                )
        );

        ResponseEntity<ApiResponse<RecommendationDtos.UnifiedRecommendationResponse>> resp = controller.getUnified(principal);
        assertNotNull(resp);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertTrue(resp.getBody().success());
    }

    @Test
    void testGetDailyEndpoint() {
        when(recommendationService.getDailyRecommendations(1L)).thenReturn(
                new RecommendationDtos.DailyPlanView(LocalDate.now(), "Focus today", Collections.emptyList())
        );

        ResponseEntity<ApiResponse<RecommendationDtos.DailyPlanView>> resp = controller.getDaily(principal);
        assertNotNull(resp);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals("Focus today", resp.getBody().data().summary());
    }

    @Test
    void testDismissEndpoint() {
        ResponseEntity<ApiResponse<Void>> resp = controller.dismiss(principal, 50L);
        assertNotNull(resp);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        verify(recommendationService, times(1)).dismissRecommendation(1L, 50L);
    }

    @Test
    void testFeedbackEndpoint() {
        RecommendationDtos.RecommendationFeedbackRequest req = new RecommendationDtos.RecommendationFeedbackRequest("HELPFUL", "Very relevant");
        ResponseEntity<ApiResponse<Void>> resp = controller.feedback(principal, 50L, req);
        assertNotNull(resp);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        verify(recommendationService, times(1)).recordFeedback(1L, 50L, "HELPFUL", "Very relevant");
    }
}
