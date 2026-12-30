package com.studentos.opportunity;

import com.studentos.common.ApiResponse;
import com.studentos.opportunity.controller.OpportunityController;
import com.studentos.opportunity.dto.OpportunityDTO;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.entity.SavedOpportunity;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.opportunity.repository.SavedOpportunityRepository;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OpportunityControllerSavedListTest {

    @Mock private OpportunityRepository opportunityRepository;
    @Mock private SavedOpportunityRepository savedOpportunityRepository;
    @Mock private OpportunitySearchService searchService;
    @Mock private OpportunityMatchService matchService;
    @Mock private OpportunityEligibilityService eligibilityService;
    @Mock private OpportunityRecommendationService recommendationService;
    @Mock private OpportunityApplicationService applicationService;
    @Mock private OpportunityActivityService activityService;
    @Mock private OpportunityAnalysisService analysisService;
    @Mock private OpportunityUrlValidator urlValidator;
    @Mock private OpportunityRateLimiter rateLimiter;

    private OpportunityController controller;

    @BeforeEach
    void setUp() {
        controller = new OpportunityController(opportunityRepository, savedOpportunityRepository,
                searchService, matchService, eligibilityService, recommendationService,
                applicationService, activityService, analysisService, urlValidator, rateLimiter);
    }

    @Test
    void savedListBulkLoadsOpportunitiesPreservesOrderAndExcludesDrafts() {
        UserPrincipal principal = new UserPrincipal(42L, "student@test.com", "ROLE_STUDENT", "STUDENT");
        SavedOpportunity firstSaved = saved(10L);
        SavedOpportunity secondSaved = saved(20L);
        Opportunity first = opportunity(10L, Opportunity.Status.ACTIVE);
        Opportunity draft = opportunity(20L, Opportunity.Status.DRAFT);

        when(savedOpportunityRepository.findByUserIdOrderBySavedAtDesc(42L))
                .thenReturn(List.of(firstSaved, secondSaved));
        when(opportunityRepository.findAllById(List.of(10L, 20L)))
                .thenReturn(List.of(draft, first));
        when(searchService.cardsForSaved(42L, List.of(first))).thenReturn(List.of());

        ApiResponse<List<OpportunityDTO>> response = controller.saved(principal);

        assertNotNull(response);
        verify(opportunityRepository).findAllById(List.of(10L, 20L));
        verify(searchService).cardsForSaved(42L, List.of(first));
    }

    private static SavedOpportunity saved(Long opportunityId) {
        SavedOpportunity saved = new SavedOpportunity();
        saved.setUserId(42L);
        saved.setOpportunityId(opportunityId);
        return saved;
    }

    private static Opportunity opportunity(Long id, Opportunity.Status status) {
        Opportunity opportunity = new Opportunity();
        opportunity.setId(id);
        opportunity.setStatus(status);
        return opportunity;
    }
}
