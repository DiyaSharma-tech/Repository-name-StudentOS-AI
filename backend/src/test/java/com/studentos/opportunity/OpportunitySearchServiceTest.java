package com.studentos.opportunity;

import com.studentos.opportunity.dto.OpportunityFilterDTO;
import com.studentos.opportunity.dto.OpportunityMatchDTO;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.repository.OpportunityApplicationRepository;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.opportunity.repository.OpportunityRequirementRepository;
import com.studentos.opportunity.repository.SavedOpportunityRepository;
import com.studentos.placement.repository.CompanyRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class OpportunitySearchServiceTest {

    @Test
    void parsesIsoDateTimeAndDateOnlyDeadlineFilters() {
        assertEquals(LocalDateTime.of(2026, 8, 20, 10, 30),
                OpportunitySearchService.parseDeadline("2026-08-20T10:30:00"));
        assertEquals(LocalDateTime.of(2026, 8, 20, 0, 0),
                OpportunitySearchService.parseDeadline("2026-08-20"));
    }

    @Test
    void ignoresInvalidDeadlineFilter() {
        assertNull(OpportunitySearchService.parseDeadline("soon"));
    }
    @Test
    void personalizedSearchReusesEligibilityFromMatchResult() {
        OpportunityRepository opportunityRepository = mock(OpportunityRepository.class);
        OpportunityRequirementRepository requirementRepository = mock(OpportunityRequirementRepository.class);
        SavedOpportunityRepository savedRepository = mock(SavedOpportunityRepository.class);
        OpportunityApplicationRepository applicationRepository = mock(OpportunityApplicationRepository.class);
        OpportunityMatchService matchService = mock(OpportunityMatchService.class);
        OpportunityEligibilityService eligibilityService = mock(OpportunityEligibilityService.class);
        CompanyRepository companyRepository = mock(CompanyRepository.class);

        Opportunity opportunity = new Opportunity();
        opportunity.setId(42L);
        opportunity.setStatus(Opportunity.Status.ACTIVE);
        when(opportunityRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(opportunity)));
        when(matchService.match(7L, opportunity)).thenReturn(new OpportunityMatchDTO(
                90, "ELIGIBLE", 100, 90, 80, 70, 100,
                List.of("java"), List.of(), List.of(), List.of(), List.of(),
                1, "EXCELLENT_MATCH", "deterministic", List.of()));

        OpportunitySearchService service = new OpportunitySearchService(
                opportunityRepository, requirementRepository, savedRepository,
                applicationRepository, matchService, eligibilityService, companyRepository, 400);
        OpportunityFilterDTO filter = new OpportunityFilterDTO(
                null, null, null, null, null, null, null, null, null,
                null, null, null, null, false, null, "RELEVANCE", 0, 10);

        var result = service.search(7L, filter);

        assertEquals(0, result.getTotalElements());
        verify(matchService).match(7L, opportunity);
        verify(eligibilityService, never()).check(anyLong(), any(Opportunity.class));
    }

    @Test
    void singleOpportunityCardReusesEligibilityFromMatchResult() {
        OpportunityRepository opportunityRepository = mock(OpportunityRepository.class);
        OpportunityRequirementRepository requirementRepository = mock(OpportunityRequirementRepository.class);
        SavedOpportunityRepository savedRepository = mock(SavedOpportunityRepository.class);
        OpportunityApplicationRepository applicationRepository = mock(OpportunityApplicationRepository.class);
        OpportunityMatchService matchService = mock(OpportunityMatchService.class);
        OpportunityEligibilityService eligibilityService = mock(OpportunityEligibilityService.class);
        CompanyRepository companyRepository = mock(CompanyRepository.class);

        Opportunity opportunity = new Opportunity();
        opportunity.setId(42L);
        opportunity.setStatus(Opportunity.Status.ACTIVE);
        when(matchService.match(7L, opportunity)).thenReturn(new OpportunityMatchDTO(
                90, "ELIGIBLE", 100, 90, 80, 70, 100,
                List.of("java"), List.of(), List.of(), List.of(), List.of(),
                1, "EXCELLENT_MATCH", "deterministic", List.of()));

        OpportunitySearchService service = new OpportunitySearchService(
                opportunityRepository, requirementRepository, savedRepository,
                applicationRepository, matchService, eligibilityService, companyRepository, 400);

        var card = service.card(7L, opportunity);

        assertEquals("ELIGIBLE", card.eligibilityStatus());
        verify(eligibilityService, never()).check(anyLong(), any(Opportunity.class));
    }

}
