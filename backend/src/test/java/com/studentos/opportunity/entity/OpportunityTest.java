package com.studentos.opportunity.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OpportunityTest {

    @Test
    void activeOpportunityWithPastDeadlineIsEffectivelyExpired() {
        Opportunity opportunity = new Opportunity();
        opportunity.setStatus(Opportunity.Status.ACTIVE);
        opportunity.setApplicationDeadline(LocalDateTime.of(2026, 8, 11, 0, 0));

        assertEquals(Opportunity.Status.EXPIRED,
                opportunity.effectiveStatus(LocalDateTime.of(2026, 8, 12, 0, 0)));
    }

    @Test
    void explicitClosedStatusIsPreserved() {
        Opportunity opportunity = new Opportunity();
        opportunity.setStatus(Opportunity.Status.CLOSED);
        opportunity.setApplicationDeadline(LocalDateTime.of(2026, 8, 11, 0, 0));

        assertEquals(Opportunity.Status.CLOSED,
                opportunity.effectiveStatus(LocalDateTime.of(2026, 8, 12, 0, 0)));
    }
}
