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
}
