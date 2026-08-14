package com.studentos.opportunity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
