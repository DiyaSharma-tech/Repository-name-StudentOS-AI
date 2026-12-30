package com.studentos.opportunity;

import com.studentos.opportunity.dto.OpportunityMatchDTO;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.opportunity.repository.OpportunityRequirementRepository;
import com.studentos.opportunity.repository.SavedOpportunityRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class OpportunityRecommendationServiceTest {

    @Test
    void reusesEligibilityFromMatchInsteadOfCheckingItAgain() {
        OpportunityRepository opportunityRepository = mock(OpportunityRepository.class);
        OpportunityRequirementRepository requirementRepository = mock(OpportunityRequirementRepository.class);
        OpportunityMatchService matchService = mock(OpportunityMatchService.class);
        OpportunityEligibilityService eligibilityService = mock(OpportunityEligibilityService.class);
        OpportunitySearchService searchService = mock(OpportunitySearchService.class);
        SavedOpportunityRepository savedRepository = mock(SavedOpportunityRepository.class);

        Opportunity opportunity = new Opportunity();
        opportunity.setId(42L);
        opportunity.setTitle("Backend Engineer");
        opportunity.setStatus(Opportunity.Status.ACTIVE);
        when(opportunityRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(opportunity)));
        when(matchService.match(7L, opportunity)).thenReturn(new OpportunityMatchDTO(
                88, "ELIGIBLE", 100, 90, 80, 70, 100,
                List.of("java"), List.of(), List.of(), List.of(), List.of(),
                1, "EXCELLENT_MATCH", "deterministic", List.of()));
        when(requirementRepository.findByOpportunityId(42L)).thenReturn(Optional.empty());
        when(savedRepository.existsByUserIdAndOpportunityId(7L, 42L)).thenReturn(false);

        OpportunityRecommendationService service = new OpportunityRecommendationService(
                opportunityRepository, requirementRepository, matchService, eligibilityService,
                searchService, savedRepository, 8, 400);

        var recommendations = service.recommend(7L, 1);

        assertEquals(1, recommendations.size());
        assertEquals("ELIGIBLE", recommendations.get(0).opportunity().eligibilityStatus());
        verify(matchService).match(7L, opportunity);
        verify(eligibilityService, never()).check(anyLong(), any(Opportunity.class));
    }
}
